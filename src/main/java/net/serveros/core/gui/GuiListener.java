package net.serveros.core.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;

/**
 * Isolated event listener securing custom GUIs against item duplication, theft, and invalid clicks.
 */
public class GuiListener implements Listener {

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Inventory topInventory = event.getView().getTopInventory();
        if (!(topInventory.getHolder() instanceof Gui gui)) {
            return;
        }

        int rawSlot = event.getRawSlot();

        // Click inside the GUI container
        if (rawSlot >= 0 && rawSlot < gui.getSize()) {
            event.setCancelled(true);
            GuiButton button = gui.getButton(rawSlot);
            if (button != null) {
                GuiContext context = new GuiContext(player, rawSlot, event.getClick(), event.getCurrentItem(), event);
                button.handleClick(context);
            }
            return;
        }

        // Click inside player inventory while GUI is open
        if (event.isShiftClick() || event.getClick().isKeyboardClick() || event.getClick() == ClickType.DOUBLE_CLICK) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInventoryDrag(InventoryDragEvent event) {
        Inventory topInventory = event.getView().getTopInventory();
        if (!(topInventory.getHolder() instanceof Gui gui)) {
            return;
        }

        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot < gui.getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getInventory().getHolder() instanceof Gui gui && event.getPlayer() instanceof Player player) {
            gui.handleClose(player);
        }
    }
}
