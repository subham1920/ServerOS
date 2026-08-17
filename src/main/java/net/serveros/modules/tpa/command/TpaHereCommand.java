package net.serveros.modules.tpa.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.tpa.gui.TpaPlayerSelectionGui;
import net.serveros.modules.tpa.model.TpaResult;
import net.serveros.modules.tpa.model.TpaType;
import net.serveros.modules.tpa.service.TpaService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /tpahere [player]} requesting target player to teleport to the sender.
 */
public class TpaHereCommand extends ServerOSCommand {

    private final TpaService tpaService;
    private final TpaPlayerSelectionGui playerSelectionGui;

    public TpaHereCommand(ServerOSPlugin plugin, TpaService tpaService, TpaPlayerSelectionGui playerSelectionGui) {
        super(plugin, "tpahere", "Request another player to teleport to you", "/tpahere [player]", List.of("teleportaskhere"), "serveros.tpa.here", true);
        this.tpaService = Objects.requireNonNull(tpaService, "tpaService cannot be null");
        this.playerSelectionGui = Objects.requireNonNull(playerSelectionGui, "playerSelectionGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        // /tpahere -> Open Player Selection GUI
        if (context.getArgCount() == 0) {
            playerSelectionGui.open(player, TpaType.HERE, 0);
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = plugin.getServer().getPlayer(targetName);

        if (target == null || !target.isOnline()) {
            context.reply("general.player-not-found", PlaceholderRegistry.of("target", targetName));
            return true;
        }

        TpaResult result = tpaService.createRequest(player, target, TpaType.HERE);
        switch (result) {
            case SELF_REQUEST -> context.reply("tpa.self-request");
            case TARGET_OFFLINE -> context.reply("general.player-not-found", PlaceholderRegistry.of("target", targetName));
            case REQUEST_COOLDOWN -> {
                double remaining = plugin.getCooldownService().getRemainingSeconds("tpa:request", player.getUniqueId());
                context.reply("general.command-cooldown", PlaceholderRegistry.of("seconds", String.format("%.1f", remaining)));
            }
            case TARGET_DISABLED_TPA -> context.reply("tpa.target-disabled-tpa", PlaceholderRegistry.of("player", target.getName()));
            case ALREADY_PENDING -> context.reply("tpa.already-pending", PlaceholderRegistry.of("player", target.getName()));
            case SUCCESS -> {
                // Notifications dispatched in service
            }
            default -> context.reply("tpa.request-error");
        }

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (!context.isPlayer() || context.getArgCount() != 1) {
            return Collections.emptyList();
        }

        String search = context.getArg(0, "").toLowerCase();
        return plugin.getServer().getOnlinePlayers().stream()
                .filter(p -> !p.getUniqueId().equals(context.getPlayer().getUniqueId()))
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
