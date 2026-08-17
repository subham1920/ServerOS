package net.serveros.core.gui;

import net.serveros.ServerOSPlugin;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * Service managing inventory GUIs and event listener registration.
 */
public class GuiService {

    private final ServerOSPlugin plugin;
    private GuiListener guiListener;

    public GuiService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void init() {
        this.guiListener = new GuiListener();
        plugin.getServer().getPluginManager().registerEvents(guiListener, plugin);
    }

    /**
     * Opens a GUI for a player safely.
     *
     * @param player Target player
     * @param gui    GUI to open
     */
    public void openGui(Player player, Gui gui) {
        if (player == null || gui == null) {
            return;
        }
        gui.open(player);
    }

    /**
     * Closes all currently open ServerOS GUIs on shutdown.
     */
    public void closeAll() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Gui) {
                player.closeInventory();
            }
        }
    }
}
