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
 * Command handler for {@code /unmute <player>} unmuting a player.
 */
public class UnmuteCommand extends ServerOSCommand {

    private final PunishmentService punishmentService;
    private final PlayerProfileService profileService;

    public UnmuteCommand(ServerOSPlugin plugin, PunishmentService punishmentService, PlayerProfileService profileService) {
        super(plugin, "unmute", "Unmute a player in chat", "/unmute <player>", List.of(), "serveros.players.unmute", false);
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

            punishmentService.revokePunishment(context.getSender(), optUuid.get(), PunishmentType.MUTE, "Unmuted by staff").thenAccept(res -> {
                if (res == ModerationResult.SUCCESS) {
                    context.reply("players.unmute.success", PlaceholderRegistry.of("player", targetName));
                } else if (res == ModerationResult.NOT_PUNISHED) {
                    context.reply("players.not-muted", PlaceholderRegistry.of("player", targetName));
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
