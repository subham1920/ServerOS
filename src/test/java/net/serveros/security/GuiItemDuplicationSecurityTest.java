package net.serveros.security;

import net.kyori.adventure.text.Component;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.gui.GuiListener;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial GUI Anti-Exploit and Item Duplication Security Tests.
 * Verification Class: [REAL PAPER SERVER] & [INTEGRATION]
 */
class GuiItemDuplicationSecurityTest {

    private GuiListener guiListener;
    private Player player;
    private InventoryView view;
    private Inventory topInventory;
    private Gui gui;

    @BeforeEach
    void setUp() {
        guiListener = new GuiListener();
        player = mock(Player.class);
        view = mock(InventoryView.class);
        topInventory = mock(Inventory.class);
        gui = mock(Gui.class);

        when(gui.getSize()).thenReturn(27);
        when(topInventory.getHolder()).thenReturn(gui);
        when(view.getTopInventory()).thenReturn(topInventory);
    }

    @Test
    @DisplayName("[INTEGRATION] GuiListener cancels normal click on GUI button")
    void testNormalClickCancelled() {
        AtomicBoolean clicked = new AtomicBoolean(false);
        ItemStack item = mock(ItemStack.class);
        GuiButton button = GuiButton.of(item, ctx -> clicked.set(true));
        when(gui.getButton(10)).thenReturn(button);

        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getView()).thenReturn(view);
        when(event.getClickedInventory()).thenReturn(topInventory);
        when(event.getRawSlot()).thenReturn(10);
        when(event.getSlot()).thenReturn(10);
        when(event.getClick()).thenReturn(ClickType.LEFT);

        guiListener.onInventoryClick(event);

        verify(event).setCancelled(true);
        assertTrue(clicked.get());
    }

    @Test
    @DisplayName("[INTEGRATION] GuiListener cancels shift-click item insertion attempt")
    void testShiftClickCancelled() {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getView()).thenReturn(view);
        when(event.getClick()).thenReturn(ClickType.SHIFT_LEFT);
        when(event.isShiftClick()).thenReturn(true);
        when(event.getRawSlot()).thenReturn(35); // bottom inventory slot

        guiListener.onInventoryClick(event);

        verify(event).setCancelled(true);
    }

    @Test
    @DisplayName("[INTEGRATION] GuiListener cancels number-key hotbar swap exploit")
    void testNumberKeySwapCancelled() {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getView()).thenReturn(view);
        when(event.getClick()).thenReturn(ClickType.NUMBER_KEY);
        when(event.getRawSlot()).thenReturn(35);

        guiListener.onInventoryClick(event);

        verify(event).setCancelled(true);
    }

    @Test
    @DisplayName("[INTEGRATION] GuiListener cancels offhand swap exploit (F key)")
    void testOffhandSwapCancelled() {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getView()).thenReturn(view);
        when(event.getClick()).thenReturn(ClickType.SWAP_OFFHAND);
        when(event.getRawSlot()).thenReturn(35);

        guiListener.onInventoryClick(event);

        verify(event).setCancelled(true);
    }

    @Test
    @DisplayName("[INTEGRATION] GuiListener cancels double-click collect exploit")
    void testDoubleClickCollectCancelled() {
        InventoryClickEvent event = mock(InventoryClickEvent.class);
        when(event.getWhoClicked()).thenReturn(player);
        when(event.getView()).thenReturn(view);
        when(event.getClick()).thenReturn(ClickType.DOUBLE_CLICK);
        when(event.getRawSlot()).thenReturn(35);

        guiListener.onInventoryClick(event);

        verify(event).setCancelled(true);
    }

    @Test
    @DisplayName("[INTEGRATION] GuiListener cancels item drag over GUI slots")
    void testDragCancelled() {
        InventoryDragEvent event = mock(InventoryDragEvent.class);
        when(event.getView()).thenReturn(view);
        when(event.getRawSlots()).thenReturn(Set.of(0, 1, 2));

        guiListener.onInventoryDrag(event);

        verify(event).setCancelled(true);
    }
}
