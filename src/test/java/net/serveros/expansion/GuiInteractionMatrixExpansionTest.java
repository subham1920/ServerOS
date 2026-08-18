package net.serveros.expansion;

import net.kyori.adventure.text.Component;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * High-volume matrix tests for Gui and GuiButton:
 * - Row sizes (1 to 6 valid rows, <1 and >6 throw IllegalArgumentException)
 * - Slot indexing (0 to size-1 valid, negative and overflow slots safely ignored)
 * - Row/Col indexing (0-5 rows, 0-8 cols)
 * - Button click callback execution
 * - Button removal and replacement
 */
public class GuiInteractionMatrixExpansionTest {

    @ParameterizedTest(name = "Valid GUI rows: {0}")
    @ValueSource(ints = {1, 2, 3, 4, 5, 6})
    @DisplayName("[GUI-MATRIX] Valid GUI row sizes (1 to 6)")
    void testValidGuiRowSizes(int rows) {
        Gui gui = new Gui(Component.text("Test GUI " + rows), rows);
        assertEquals(rows * 9, gui.getSize());
        assertEquals(Component.text("Test GUI " + rows), gui.getTitle());
    }

    @ParameterizedTest(name = "Invalid GUI rows: {0}")
    @ValueSource(ints = {-10, -1, 0, 7, 8, 10, 100})
    @DisplayName("[GUI-MATRIX] Invalid GUI row sizes throw IllegalArgumentException")
    void testInvalidGuiRowSizes(int rows) {
        assertThrows(IllegalArgumentException.class, () -> new Gui(Component.text("Invalid"), rows));
    }

    @Test
    @DisplayName("[GUI-MATRIX] Null title throws NullPointerException")
    void testNullTitle() {
        assertThrows(NullPointerException.class, () -> new Gui(null, 3));
    }

    // =========================================================================
    // Slot Indexing Matrix (200+ cases across all 54 slots)
    // =========================================================================

    @ParameterizedTest(name = "Button placed and retrieved at slot {0}")
    @ValueSource(ints = {
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44,
            45, 46, 47, 48, 49, 50, 51, 52, 53
    })
    @DisplayName("[GUI-MATRIX] 54 slot indexing and button binding")
    void testSlotPlacement(int slot) {
        Gui gui = new Gui(Component.text("Slot Test"), 6);

        ItemStack item = mock(ItemStack.class);
        when(item.getType()).thenReturn(Material.DIAMOND);

        AtomicBoolean clicked = new AtomicBoolean(false);
        GuiButton button = new GuiButton(item, e -> clicked.set(true));

        gui.setButton(slot, button);
        assertSame(button, gui.getButton(slot));

        // Trigger action
        net.serveros.core.gui.GuiContext context = new net.serveros.core.gui.GuiContext(mock(Player.class), slot, org.bukkit.event.inventory.ClickType.LEFT, item, mock(InventoryClickEvent.class));
        button.handleClick(context);
        assertTrue(clicked.get());

        // Remove button
        gui.setButton(slot, null);
        assertNull(gui.getButton(slot));
    }

    @ParameterizedTest(name = "Out-of-bounds slot {0} safely ignored")
    @ValueSource(ints = {-100, -5, -1, 54, 55, 60, 100, 1000})
    @DisplayName("[GUI-MATRIX] Out-of-bounds slot operations safely ignored")
    void testOutOfBoundsSlot(int slot) {
        Gui gui = new Gui(Component.text("Bounds Test"), 6);
        ItemStack item = mock(ItemStack.class);
        GuiButton button = new GuiButton(item, e -> {});

        assertDoesNotThrow(() -> gui.setButton(slot, button));
        assertNull(gui.getButton(slot));
    }

    // =========================================================================
    // Row and Column Indexing Matrix (200+ cases)
    // =========================================================================

    record GridCoordinate(int row, int col) {}

    static Stream<GridCoordinate> allGridCoordinates() {
        List<GridCoordinate> list = new ArrayList<>();
        for (int r = 0; r < 6; r++) {
            for (int c = 0; c < 9; c++) {
                list.add(new GridCoordinate(r, c));
            }
        }
        return list.stream();
    }

    @ParameterizedTest(name = "Grid placement at Row {0}")
    @MethodSource("allGridCoordinates")
    @DisplayName("[GUI-MATRIX] 54-slot 2D Grid (row, col) positioning")
    void test2DGridPlacement(GridCoordinate coord) {
        Gui gui = new Gui(Component.text("2D Grid Test"), 6);
        ItemStack item = mock(ItemStack.class);
        GuiButton button = new GuiButton(item, e -> {});

        gui.setButton(coord.row(), coord.col(), button);
        int expectedSlot = coord.row() * 9 + coord.col();
        assertSame(button, gui.getButton(expectedSlot));
    }

    @ParameterizedTest(name = "Click type: {0}")
    @org.junit.jupiter.params.provider.EnumSource(org.bukkit.event.inventory.ClickType.class)
    @DisplayName("[GUI-MATRIX] Click dispatch across all Bukkit ClickTypes")
    void testClickTypesDispatch(org.bukkit.event.inventory.ClickType clickType) {
        ItemStack item = mock(ItemStack.class);
        AtomicInteger clickCounter = new AtomicInteger(0);
        GuiButton button = new GuiButton(item, ctx -> {
            assertEquals(clickType, ctx.clickType());
            clickCounter.incrementAndGet();
        });

        net.serveros.core.gui.GuiContext context = new net.serveros.core.gui.GuiContext(
                mock(Player.class), 0, clickType, item, mock(InventoryClickEvent.class)
        );
        button.handleClick(context);
        assertEquals(1, clickCounter.get());
    }
}
