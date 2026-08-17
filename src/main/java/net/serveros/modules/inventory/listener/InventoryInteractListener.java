package net.serveros.modules.inventory.listener;

import net.serveros.core.gui.Gui;
import net.serveros.modules.inventory.gui.EnderChestViewerGui;
import net.serveros.modules.inventory.gui.InventoryViewerGui;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;

/**
 * Listener intercepting and securing inventory transactions within administrative GUIs.
 * Prevents dragging, shift-clicking, number-key swaps, and cursor item leakage.
 */
public class InventoryInteractListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (!(holder instanceof Gui)) return;

        if (holder instanceof InventoryViewerGui || holder instanceof EnderChestViewerGui) {
            ClickType click = event.getClick();

            // Block dangerous click types that could desync or bypass slot validation
            if (click == ClickType.SHIFT_LEFT || click == ClickType.SHIFT_RIGHT ||
                    click == ClickType.NUMBER_KEY || click == ClickType.DOUBLE_CLICK ||
                    click == ClickType.SWAP_OFFHAND) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof InventoryViewerGui || holder instanceof EnderChestViewerGui) {
            // Block drag operations across administrative GUI slots
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        InventoryHolder holder = event.getInventory().getHolder();
        if (holder instanceof InventoryViewerGui || holder instanceof EnderChestViewerGui) {
            // Safe cursor resolution: return item on cursor to player or drop naturally
            ItemStack cursor = player.getItemOnCursor();
            if (!isAir(cursor)) {
                player.setItemOnCursor(null);
                var overflow = player.getInventory().addItem(cursor);
                for (ItemStack remaining : overflow.values()) {
                    if (!isAir(remaining) && player.getWorld() != null) {
                        player.getWorld().dropItemNaturally(player.getLocation(), remaining);
                    }
                }
            }
        }
    }

    private boolean isAir(ItemStack item) {
        if (item == null) return true;
        try {
            return item.getType().isAir();
        } catch (Throwable ignored) {
            return item.getType() == Material.AIR;
        }
    }
}
