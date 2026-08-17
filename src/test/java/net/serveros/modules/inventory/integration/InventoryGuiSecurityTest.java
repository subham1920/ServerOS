package net.serveros.modules.inventory.integration;

import net.serveros.modules.inventory.gui.InventoryViewerGui;
import net.serveros.modules.inventory.listener.InventoryInteractListener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class InventoryGuiSecurityTest {

    private InventoryInteractListener interactListener;
    private InventoryView view;

    @BeforeEach
    void setUp() {
        InventoryViewerGui gui = Mockito.mock(InventoryViewerGui.class);
        interactListener = new InventoryInteractListener();

        view = Mockito.mock(InventoryView.class);
        Inventory inventory = Mockito.mock(Inventory.class);
        when(inventory.getHolder()).thenReturn(gui);
        when(view.getTopInventory()).thenReturn(inventory);
    }

    @Test
    @DisplayName("Should cancel shift-click in administrative inventory GUIs")
    void shouldBlockShiftClick() {
        InventoryClickEvent event = new InventoryClickEvent(
                view,
                InventoryType.SlotType.CONTAINER,
                0,
                ClickType.SHIFT_LEFT,
                InventoryAction.MOVE_TO_OTHER_INVENTORY
        );

        interactListener.onInventoryClick(event);
        assertTrue(event.isCancelled());
    }

    @Test
    @DisplayName("Should cancel number key swap in administrative inventory GUIs")
    void shouldBlockNumberKeySwap() {
        InventoryClickEvent event = new InventoryClickEvent(
                view,
                InventoryType.SlotType.CONTAINER,
                0,
                ClickType.NUMBER_KEY,
                InventoryAction.HOTBAR_SWAP
        );

        interactListener.onInventoryClick(event);
        assertTrue(event.isCancelled());
    }

    @Test
    @DisplayName("Should cancel double-click collection in administrative inventory GUIs")
    void shouldBlockDoubleClick() {
        InventoryClickEvent event = new InventoryClickEvent(
                view,
                InventoryType.SlotType.CONTAINER,
                0,
                ClickType.DOUBLE_CLICK,
                InventoryAction.COLLECT_TO_CURSOR
        );

        interactListener.onInventoryClick(event);
        assertTrue(event.isCancelled());
    }

    @Test
    @DisplayName("Should cancel offhand swap in administrative inventory GUIs")
    void shouldBlockOffhandSwap() {
        InventoryClickEvent event = new InventoryClickEvent(
                view,
                InventoryType.SlotType.CONTAINER,
                0,
                ClickType.SWAP_OFFHAND,
                InventoryAction.HOTBAR_SWAP
        );

        interactListener.onInventoryClick(event);
        assertTrue(event.isCancelled());
    }
}
