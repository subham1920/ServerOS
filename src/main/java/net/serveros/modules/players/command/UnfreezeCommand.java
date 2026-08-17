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
 * Command handler for {@code /unfreeze <player>} unfreezing a player.
 */
public class UnfreezeCommand extends ServerOSCommand {

    private final PlayerFreezeService freezeService;

    public UnfreezeCommand(ServerOSPlugin plugin, PlayerFreezeService freezeService) {
        super(plugin, "unfreeze", "Unfreeze a player", "/unfreeze <player>", List.of("unss"), "serveros.players.freeze", false);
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

        freezeService.unfreeze(context.getSender(), target, "Unfrozen by staff").thenAccept(res -> {
            if (res == ModerationResult.SUCCESS) {
                context.reply("players.freeze.unfrozen-success", PlaceholderRegistry.of("player", target.getName()));
            } else if (res == ModerationResult.NOT_PUNISHED) {
                context.reply("players.freeze.not-frozen", PlaceholderRegistry.of("player", target.getName()));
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
