package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.punishment.model.ModerationResult;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /tempban <player> <duration> [reason]} temporarily banning a player.
 */
public class TempBanCommand extends ServerOSCommand {

    private final PunishmentService punishmentService;
    private final PlayerProfileService profileService;

    public TempBanCommand(ServerOSPlugin plugin, PunishmentService punishmentService, PlayerProfileService profileService) {
        super(plugin, "tempban", "Temporarily ban a player from the server", "/tempban <player> <duration> [reason]", List.of("tban"), "serveros.players.tempban", false);
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() < 2) {
            context.reply("general.invalid-arguments", PlaceholderRegistry.of("usage", getUsage()));
            return true;
        }

        String targetName = context.getArg(0, "");
        String durationStr = context.getArg(1, "");
        long duration = punishmentService.parseDuration(durationStr);

        if (duration <= 0) {
            context.reply("players.invalid-duration", PlaceholderRegistry.of("duration", durationStr));
            return true;
        }

        String reason = context.getArgCount() > 2 ? context.getArgsAsString(2) : "Temporarily banned by an operator.";

        profileService.resolveTargetUuid(targetName).thenAccept(optUuid -> {
            if (optUuid.isEmpty()) {
                context.reply("players.not-found", PlaceholderRegistry.of("target", targetName));
                return;
            }

            punishmentService.punish(context.getSender(), optUuid.get(), targetName, PunishmentType.TEMP_BAN, reason, duration).thenAccept(res -> {
                if (res == ModerationResult.SUCCESS) {
                    context.reply("players.tempban.success",
                            PlaceholderRegistry.of("player", targetName),
                            PlaceholderRegistry.of("duration", TextUtils.formatDuration(duration))
                    );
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
        if (context.getArgCount() == 1) {
            String search = context.getArg(0, "").toLowerCase();
            return getPlugin().getServer().getOnlinePlayers().stream()
                    .map(p -> p.getName())
                    .filter(name -> name.toLowerCase().startsWith(search))
                    .toList();
        } else if (context.getArgCount() == 2) {
            return List.of("15m", "1h", "12h", "1d", "7d", "30d");
        }
        return Collections.emptyList();
    }
}
