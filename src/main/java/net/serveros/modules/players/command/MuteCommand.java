package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.punishment.model.ModerationResult;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /mute <player> [reason]} permanently muting a player.
 */
public class MuteCommand extends ServerOSCommand {

    private final PunishmentService punishmentService;
    private final PlayerProfileService profileService;

    public MuteCommand(ServerOSPlugin plugin, PunishmentService punishmentService, PlayerProfileService profileService) {
        super(plugin, "mute", "Permanently mute a player in chat", "/mute <player> [reason]", List.of(), "serveros.players.mute", false);
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            context.reply("general.invalid-arguments", PlaceholderRegistry.of("usage", getUsage()));
            return true;
        }

        String targetName = context.getArg(0, "");
        String reason = context.getArgCount() > 1 ? context.getArgsAsString(1) : "Muted by an operator.";

        profileService.resolveTargetUuid(targetName).thenAccept(optUuid -> {
            if (optUuid.isEmpty()) {
                context.reply("players.not-found", PlaceholderRegistry.of("target", targetName));
                return;
            }

            punishmentService.punish(context.getSender(), optUuid.get(), targetName, PunishmentType.MUTE, reason, -1L).thenAccept(res -> {
                if (res == ModerationResult.SUCCESS) {
                    context.reply("players.mute.success", PlaceholderRegistry.of("player", targetName));
                } else if (res == ModerationResult.INSUFFICIENT_AUTHORITY) {
                    context.reply("players.authority-error");
                } else {
                    context.reply("players.action-failed");
                }
            });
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
                .map(p -> p.getName())
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
