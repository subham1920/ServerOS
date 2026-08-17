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
 * Command handler for {@code /unban <player/uuid>} unbanning a player.
 */
public class UnbanCommand extends ServerOSCommand {

    private final PunishmentService punishmentService;
    private final PlayerProfileService profileService;

    public UnbanCommand(ServerOSPlugin plugin, PunishmentService punishmentService, PlayerProfileService profileService) {
        super(plugin, "unban", "Pardon and unban a player", "/unban <player>", List.of("pardon"), "serveros.players.unban", false);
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

        profileService.resolveTargetUuid(targetName).thenAccept(optUuid -> {
            if (optUuid.isEmpty()) {
                context.reply("players.not-found", PlaceholderRegistry.of("target", targetName));
                return;
            }

            punishmentService.revokePunishment(context.getSender(), optUuid.get(), PunishmentType.BAN, "Unbanned by staff").thenAccept(res -> {
                if (res == ModerationResult.SUCCESS) {
                    context.reply("players.unban.success", PlaceholderRegistry.of("player", targetName));
                } else if (res == ModerationResult.NOT_PUNISHED) {
                    context.reply("players.not-banned", PlaceholderRegistry.of("player", targetName));
                } else {
                    context.reply("players.action-failed");
                }
            });
        });

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        return Collections.emptyList();
    }
}
