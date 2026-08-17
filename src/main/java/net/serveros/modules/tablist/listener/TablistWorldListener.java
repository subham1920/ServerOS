package net.serveros.modules.tablist.listener;

import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;

import java.util.Objects;

/**
 * Listener updating world-specific tablist placeholders upon world transition.
 */
public class TablistWorldListener implements Listener {

    private final TablistService tablistService;

    public TablistWorldListener(TablistService tablistService) {
        this.tablistService = Objects.requireNonNull(tablistService, "tablistService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        tablistService.updatePlayer(event.getPlayer());
    }
}
