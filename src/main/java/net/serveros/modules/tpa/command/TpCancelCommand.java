package net.serveros.modules.tpa.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.tpa.gui.TpaOutgoingRequestsGui;
import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaResult;
import net.serveros.modules.tpa.service.TpaService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Command handler for {@code /tpcancel [player]} cancelling outgoing teleport requests or warmups.
 */
public class TpCancelCommand extends ServerOSCommand {

    private final TpaService tpaService;
    private final TpaOutgoingRequestsGui outgoingRequestsGui;

    public TpCancelCommand(ServerOSPlugin plugin, TpaService tpaService, TpaOutgoingRequestsGui outgoingRequestsGui) {
        super(plugin, "tpcancel", "Cancel an outgoing teleport request or warmup", "/tpcancel [player]", List.of("tpabort"), "serveros.tpa.cancel", true);
        this.tpaService = Objects.requireNonNull(tpaService, "tpaService cannot be null");
        this.outgoingRequestsGui = Objects.requireNonNull(outgoingRequestsGui, "outgoingRequestsGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            List<TpaRequest> outgoing = tpaService.getOutgoingRequests(player.getUniqueId());

            if (outgoing.size() > 1) {
                outgoingRequestsGui.open(player, 0);
                return true;
            }

            // Exactly 1 request or active warmup -> cancel directly
            TpaResult result = tpaService.cancelRequest(player, null);
            handleResult(context, result, outgoing.isEmpty() ? "" : outgoing.getFirst().getTargetName());
            return true;
        }

        String targetName = context.getArg(0, "");
        @SuppressWarnings("deprecation")
        OfflinePlayer target = plugin.getServer().getOfflinePlayer(targetName);
        UUID targetUuid = target.getUniqueId();

        TpaResult result = tpaService.cancelRequest(player, targetUuid);
        handleResult(context, result, targetName);
        return true;
    }

    private void handleResult(CommandContext context, TpaResult result, String targetName) {
        switch (result) {
            case NO_PENDING_REQUEST -> {
                if (targetName.isEmpty()) {
                    context.reply("tpa.no-outgoing-request");
                } else {
                    context.reply("tpa.no-outgoing-request-to", PlaceholderRegistry.of("player", targetName));
                }
            }
            case ALREADY_RESOLVED -> context.reply("tpa.request-already-resolved");
            case SUCCESS -> {
                // Handled in service
            }
            default -> context.reply("tpa.request-error");
        }
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (!context.isPlayer() || context.getArgCount() != 1) {
            return Collections.emptyList();
        }

        String search = context.getArg(0, "").toLowerCase();
        return tpaService.getOutgoingRequests(context.getPlayer().getUniqueId()).stream()
                .map(TpaRequest::getTargetName)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
