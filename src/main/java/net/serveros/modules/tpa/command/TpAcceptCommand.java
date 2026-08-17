package net.serveros.modules.tpa.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.tpa.gui.TpaIncomingRequestsGui;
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
 * Command handler for {@code /tpaccept [player]} accepting teleport requests.
 */
public class TpAcceptCommand extends ServerOSCommand {

    private final TpaService tpaService;
    private final TpaIncomingRequestsGui incomingRequestsGui;

    public TpAcceptCommand(ServerOSPlugin plugin, TpaService tpaService, TpaIncomingRequestsGui incomingRequestsGui) {
        super(plugin, "tpaccept", "Accept a pending teleport request", "/tpaccept [player]", List.of("tpyes"), "serveros.tpa.accept", true);
        this.tpaService = Objects.requireNonNull(tpaService, "tpaService cannot be null");
        this.incomingRequestsGui = Objects.requireNonNull(incomingRequestsGui, "incomingRequestsGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            List<TpaRequest> incoming = tpaService.getIncomingRequests(player.getUniqueId());
            if (incoming.isEmpty()) {
                context.reply("tpa.no-pending-request");
                return true;
            }

            if (incoming.size() > 1) {
                incomingRequestsGui.open(player, 0);
                return true;
            }

            // Exactly 1 request -> accept directly
            TpaResult result = tpaService.acceptRequest(player, null);
            handleResult(context, result, incoming.getFirst().getRequesterName());
            return true;
        }

        String targetName = context.getArg(0, "");
        @SuppressWarnings("deprecation")
        OfflinePlayer target = plugin.getServer().getOfflinePlayer(targetName);
        UUID requesterUuid = target.getUniqueId();

        TpaResult result = tpaService.acceptRequest(player, requesterUuid);
        handleResult(context, result, targetName);
        return true;
    }

    private void handleResult(CommandContext context, TpaResult result, String targetName) {
        switch (result) {
            case NO_PENDING_REQUEST -> context.reply("tpa.no-pending-request-from", PlaceholderRegistry.of("player", targetName));
            case REQUEST_EXPIRED -> context.reply("tpa.request-expired-error");
            case ALREADY_RESOLVED -> context.reply("tpa.request-already-resolved");
            case SUCCESS -> {
                // Notifications sent in service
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
        return tpaService.getIncomingRequests(context.getPlayer().getUniqueId()).stream()
                .map(TpaRequest::getRequesterName)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
