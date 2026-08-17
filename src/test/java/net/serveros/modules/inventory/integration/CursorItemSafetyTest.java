package net.serveros.modules.inventory.integration;

import net.serveros.modules.inventory.gui.InventoryViewerGui;
import net.serveros.modules.inventory.listener.InventoryInteractListener;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.HashMap;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class CursorItemSafetyTest {

    private InventoryInteractListener interactListener;
    private Player player;
    private PlayerInventory playerInventory;
    private InventoryView view;

    @BeforeEach
    void setUp() {
        InventoryViewerGui gui = Mockito.mock(InventoryViewerGui.class);
        interactListener = new InventoryInteractListener();

        player = Mockito.mock(Player.class);
        playerInventory = Mockito.mock(PlayerInventory.class);
        when(player.getInventory()).thenReturn(playerInventory);
        when(playerInventory.addItem(any(ItemStack.class))).thenReturn(new HashMap<>());

        view = Mockito.mock(InventoryView.class);
        Inventory inventory = Mockito.mock(Inventory.class);
        when(inventory.getHolder()).thenReturn(gui);
        when(view.getTopInventory()).thenReturn(inventory);
        when(view.getPlayer()).thenReturn(player);
    }

    @Test
    @DisplayName("Should return cursor item to player when closing administrative GUI")
    void shouldReturnCursorItemOnClose() {
        ItemStack cursorItem = Mockito.mock(ItemStack.class);
        when(cursorItem.getType()).thenReturn(Material.DIRT);
        when(cursorItem.getAmount()).thenReturn(1);
        when(player.getItemOnCursor()).thenReturn(cursorItem);

        InventoryCloseEvent event = new InventoryCloseEvent(view);
        interactListener.onInventoryClose(event);

        verify(player, times(1)).setItemOnCursor(null);
        verify(playerInventory, times(1)).addItem(cursorItem);
    }
}
