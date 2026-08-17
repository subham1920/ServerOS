package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.players.gui.PlayerListGui;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /players} opening the paginated Player Browser GUI.
 */
public class PlayersCommand extends ServerOSCommand {

    private final PlayerListGui playerListGui;

    public PlayersCommand(ServerOSPlugin plugin, PlayerListGui playerListGui) {
        super(plugin, "players", "Open the graphical player browser", "/players", List.of("plist", "playerlist"), "serveros.players.list", true);
        this.playerListGui = Objects.requireNonNull(playerListGui, "playerListGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();
        playerListGui.open(player, 0);
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        return Collections.emptyList();
    }
}
