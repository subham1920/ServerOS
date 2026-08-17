package net.serveros.modules.tablist.listener;

import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;

/**
 * Listener handling tablist initialization on join and cache eviction on quit.
 */
public class TablistPlayerListener implements Listener {

    private final TablistService tablistService;

    public TablistPlayerListener(TablistService tablistService) {
        this.tablistService = Objects.requireNonNull(tablistService, "tablistService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        tablistService.updatePlayer(event.getPlayer());
        tablistService.updateAllHeaderFooter();
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        tablistService.invalidatePlayer(event.getPlayer().getUniqueId());
        tablistService.updateAllHeaderFooter();
    }
}
