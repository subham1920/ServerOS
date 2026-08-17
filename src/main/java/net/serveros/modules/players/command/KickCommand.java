package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.punishment.model.ModerationResult;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /kick <player> [reason]} kicking an online player.
 */
public class KickCommand extends ServerOSCommand {

    private final PunishmentService punishmentService;

    public KickCommand(ServerOSPlugin plugin, PunishmentService punishmentService) {
        super(plugin, "kick", "Disconnect an online player from the server", "/kick <player> [reason]", List.of(), "serveros.players.kick", false);
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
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

        String reason = context.getArgCount() > 1 ? context.getArgsAsString(1) : "Kicked by an operator.";

        punishmentService.punish(context.getSender(), target.getUniqueId(), target.getName(), PunishmentType.KICK, reason, -1L).thenAccept(res -> {
            if (res == ModerationResult.SUCCESS) {
                context.reply("players.kick.success", PlaceholderRegistry.of("player", target.getName()));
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
