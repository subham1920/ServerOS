package net.serveros.core.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Reusable inventory GUI container.
 */
public class Gui implements InventoryHolder {

    private final Component title;
    private final int size;
    private final Map<Integer, GuiButton> buttons = new HashMap<>();
    private final Inventory inventory;
    private Consumer<Player> closeHandler;

    @SuppressWarnings("this-escape")
    public Gui(Component title, int rows) {
        if (rows < 1 || rows > 6) {
            throw new IllegalArgumentException("GUI rows must be between 1 and 6 (was " + rows + ")");
        }
        this.title = Objects.requireNonNull(title, "title cannot be null");
        this.size = rows * 9;
        this.inventory = (Bukkit.getServer() != null) ? Bukkit.createInventory(this, size, title) : null;
    }

    public void setButton(int slot, GuiButton button) {
        if (slot < 0 || slot >= size) {
            return;
        }
        if (button == null) {
            buttons.remove(slot);
            if (inventory != null) {
                inventory.setItem(slot, null);
            }
        } else {
            buttons.put(slot, button);
            if (inventory != null) {
                inventory.setItem(slot, button.getItemStack());
            }
        }
    }

    public void setButton(int row, int col, GuiButton button) {
        if (row < 0 || row > 5 || col < 0 || col > 8) {
            return;
        }
        int slot = row * 9 + col;
        setButton(slot, button);
    }

    public GuiButton getButton(int slot) {
        return buttons.get(slot);
    }

    public void fill(GuiButton button) {
        for (int i = 0; i < size; i++) {
            setButton(i, button);
        }
    }

    public void fillBorder(GuiButton button) {
        int rows = size / 9;
        for (int c = 0; c < 9; c++) {
            setButton(0, c, button);
            setButton(rows - 1, c, button);
        }
        for (int r = 1; r < rows - 1; r++) {
            setButton(r, 0, button);
            setButton(r, 8, button);
        }
    }

    public void onClose(Consumer<Player> closeHandler) {
        this.closeHandler = closeHandler;
    }

    public void handleClose(Player player) {
        if (closeHandler != null) {
            closeHandler.accept(player);
        }
    }

    public void open(Player player) {
        player.openInventory(inventory);
    }

    public Component getTitle() {
        return title;
    }

    public int getSize() {
        return size;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }
}
