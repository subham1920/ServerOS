package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.gui.PlayerListGui;
import net.serveros.modules.players.gui.PunishModalGui;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /punish [name]} opening the visual punishment wizard.
 */
public class PunishCommand extends ServerOSCommand {

    private final PlayerProfileService profileService;
    private final PunishModalGui punishModalGui;
    private final PlayerListGui playerListGui;

    public PunishCommand(
            ServerOSPlugin plugin,
            PlayerProfileService profileService,
            PunishModalGui punishModalGui,
            PlayerListGui playerListGui
    ) {
        super(plugin, "punish", "Open the visual punishment wizard", "/punish [name]", List.of("p"), "serveros.players.punish", true);
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
        this.punishModalGui = Objects.requireNonNull(punishModalGui, "punishModalGui cannot be null");
        this.playerListGui = Objects.requireNonNull(playerListGui, "playerListGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            playerListGui.open(player, 0);
            return true;
        }

        String targetName = context.getArg(0, "");
        profileService.resolveTargetUuid(targetName).thenAccept(optUuid -> {
            if (optUuid.isEmpty()) {
                context.reply("players.not-found", PlaceholderRegistry.of("target", targetName));
                return;
            }
            plugin.getServer().getScheduler().runTask(plugin, () -> punishModalGui.open(player, optUuid.get(), targetName));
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
