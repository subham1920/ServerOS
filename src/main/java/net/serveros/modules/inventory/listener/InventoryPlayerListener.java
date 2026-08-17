package net.serveros.modules.inventory.listener;

import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Listener capturing online player inventory changes to update open administrative GUIs in real time,
 * and saving a best-effort cached snapshot upon player quit.
 */
public class InventoryPlayerListener implements Listener {

    private final InventoryService inventoryService;
    private final InventorySyncService syncService;

    public InventoryPlayerListener(InventoryService inventoryService, InventorySyncService syncService) {
        this.inventoryService = inventoryService;
        this.syncService = syncService;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player) {
            if (syncService.hasActiveViewers(player.getUniqueId())) {
                syncService.notifyTargetInventoryChanged(player.getUniqueId());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerDropItem(PlayerDropItemEvent event) {
        Player player = event.getPlayer();
        if (syncService.hasActiveViewers(player.getUniqueId())) {
            syncService.notifyTargetInventoryChanged(player.getUniqueId());
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerPickupItem(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (syncService.hasActiveViewers(player.getUniqueId())) {
                syncService.notifyTargetInventoryChanged(player.getUniqueId());
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        // Capture best-effort snapshot on disconnect
        inventoryService.captureAndSaveSnapshot(player);

        // Notify any active viewers that target has transitioned to offline
        if (syncService.hasActiveViewers(player.getUniqueId())) {
            syncService.notifyTargetInventoryChanged(player.getUniqueId());
        }
    }
}
