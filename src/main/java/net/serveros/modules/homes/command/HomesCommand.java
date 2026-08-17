package net.serveros.modules.homes.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.homes.gui.HomesGui;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Command handler for {@code /homes [player]} opening the graphical homes interface.
 */
public class HomesCommand extends ServerOSCommand {

    private final HomesGui homesGui;

    public HomesCommand(ServerOSPlugin plugin, HomesGui homesGui) {
        super(plugin, "homes", "Open your homes menu or view another player's homes", "/homes [player]", List.of("homelist", "listhomes"), "serveros.homes.list", false);
        this.homesGui = Objects.requireNonNull(homesGui, "homesGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        // /homes -> Open own homes GUI
        if (context.getArgCount() == 0) {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            Player player = context.getPlayer();
            homesGui.open(player, player.getUniqueId(), 0);
            return true;
        }

        // /homes <player> -> Admin view target's homes
        if (context.getArgCount() >= 1) {
            if (!context.hasPermission("serveros.homes.admin.view")) {
                context.reply("general.no-permission");
                return true;
            }

            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }

            String targetName = context.getArg(0, "");
            @SuppressWarnings("deprecation")
            OfflinePlayer targetPlayer = plugin.getServer().getOfflinePlayer(targetName);
            UUID targetUuid = targetPlayer.getUniqueId();

            Player viewer = context.getPlayer();
            homesGui.open(viewer, targetUuid, 0);
            return true;
        }

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() == 1 && context.hasPermission("serveros.homes.admin.view")) {
            String search = context.getArg(0, "").toLowerCase();
            return plugin.getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(search))
                    .toList();
        }
        return Collections.emptyList();
    }
}
