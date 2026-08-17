package net.serveros.modules.warps.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.warps.gui.WarpsGui;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /warps} opening the paginated Warps GUI.
 */
public class WarpsCommand extends ServerOSCommand {

    private final WarpsGui warpsGui;

    public WarpsCommand(ServerOSPlugin plugin, WarpsGui warpsGui) {
        super(plugin, "warps", "Open the graphical warps menu", "/warps", List.of("warplist", "listwarps"), "serveros.warps.list", true);
        this.warpsGui = Objects.requireNonNull(warpsGui, "warpsGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();
        warpsGui.open(player, 0);
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        return Collections.emptyList();
    }
}
