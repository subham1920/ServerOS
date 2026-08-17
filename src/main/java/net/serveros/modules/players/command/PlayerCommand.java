package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.gui.PlayerListGui;
import net.serveros.modules.players.gui.PlayerProfileGui;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Command handler for {@code /player [name]} opening player profile and diagnostics.
 */
public class PlayerCommand extends ServerOSCommand {

    private final PlayerProfileService profileService;
    private final PlayerProfileGui profileGui;
    private final PlayerListGui playerListGui;

    public PlayerCommand(
            ServerOSPlugin plugin,
            PlayerProfileService profileService,
            PlayerProfileGui profileGui,
            PlayerListGui playerListGui
    ) {
        super(plugin, "player", "View player profile and diagnostics", "/player [name]", List.of("pinfo", "playerinfo"), "serveros.players.use", true);
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
        this.profileGui = Objects.requireNonNull(profileGui, "profileGui cannot be null");
        this.playerListGui = Objects.requireNonNull(playerListGui, "playerListGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player sender = context.getPlayer();

        if (context.getArgCount() == 0) {
            profileService.loadProfile(sender.getUniqueId()).thenAccept(opt -> {
                PlayerProfile profile = opt.orElseGet(() -> PlayerProfile.createNew(sender.getUniqueId(), sender.getName(), "0.0.0.0"));
                plugin.getServer().getScheduler().runTask(plugin, () -> profileGui.open(sender, profile));
            });
            return true;
        }

        String targetName = context.getArg(0, "");
        profileService.resolveTargetUuid(targetName).thenAccept(optUuid -> {
            if (optUuid.isEmpty()) {
                context.reply("players.not-found", PlaceholderRegistry.of("target", targetName));
                return;
            }

            profileService.loadProfile(optUuid.get()).thenAccept(optProfile -> {
                if (optProfile.isEmpty()) {
                    context.reply("players.not-found", PlaceholderRegistry.of("target", targetName));
                    return;
                }
                plugin.getServer().getScheduler().runTask(plugin, () -> profileGui.open(sender, optProfile.get()));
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
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
