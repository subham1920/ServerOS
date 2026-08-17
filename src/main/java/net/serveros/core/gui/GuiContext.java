package net.serveros.core.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Context passed to a {@link GuiButton} click action containing event metadata.
 *
 * @param player      Player who clicked
 * @param slot        Inventory slot clicked
 * @param clickType   Type of click (LEFT, RIGHT, SHIFT_LEFT, etc.)
 * @param currentItem The item currently in the slot
 * @param event       Underlying Bukkit event
 */
public record GuiContext(
        Player player,
        int slot,
        ClickType clickType,
        ItemStack currentItem,
        InventoryClickEvent event
) {
}
