package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.punishment.model.ModerationResult;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /freeze <player>} locking player movement and actions.
 */
public class FreezeCommand extends ServerOSCommand {

    private final PlayerFreezeService freezeService;

    public FreezeCommand(ServerOSPlugin plugin, PlayerFreezeService freezeService) {
        super(plugin, "freeze", "Freeze a player in place for investigation", "/freeze <player>", List.of("ss"), "serveros.players.freeze", false);
        this.freezeService = Objects.requireNonNull(freezeService, "freezeService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            context.reply("general.invalid-arguments", PlaceholderRegistry.of("usage", getUsage()));
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = getPlugin().getServer().getPlayerExact(targetName);

        if (target == null || !target.isOnline()) {
            context.reply("general.player-not-found", PlaceholderRegistry.of("target", targetName));
            return true;
        }

        if (getPlugin().getPermissionService().hasPermission(target, "serveros.players.bypass.freeze")) {
            context.reply("players.freeze.bypass-error");
            return true;
        }

        freezeService.freeze(context.getSender(), target, "Staff investigation").thenAccept(res -> {
            if (res == ModerationResult.SUCCESS) {
                context.reply("players.freeze.success", PlaceholderRegistry.of("player", target.getName()));
            } else if (res == ModerationResult.INSUFFICIENT_AUTHORITY) {
                context.reply("players.authority-error");
            } else {
                context.reply("players.action-failed");
            }
        });

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() != 1) {
            return Collections.emptyList();
        }
        String search = context.getArg(0, "").toLowerCase();
        return getPlugin().getServer().getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
