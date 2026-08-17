package net.serveros.modules.inventory.listener;

import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.inventory.service.SessionTokenService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Listener executing queued slot-level offline modifications on player join,
 * and invalidating stale offline administrative sessions.
 */
public class InventoryJoinListener implements Listener {

    private final InventoryService inventoryService;
    private final InventorySyncService syncService;
    private final SessionTokenService sessionTokenService;

    public InventoryJoinListener(
            InventoryService inventoryService,
            InventorySyncService syncService,
            SessionTokenService sessionTokenService
    ) {
        this.inventoryService = inventoryService;
        this.syncService = syncService;
        this.sessionTokenService = sessionTokenService;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // Increment session version to instantly invalidate stale offline edit callbacks
        sessionTokenService.incrementSessionVersion(player.getUniqueId());

        // Process conflict-safe slot-level queued offline modifications
        inventoryService.processPendingUpdatesOnJoin(player);

        // Notify active viewers so they refresh to live online view
        if (syncService.hasActiveViewers(player.getUniqueId())) {
            syncService.notifyTargetInventoryChanged(player.getUniqueId());
        }
    }
}
