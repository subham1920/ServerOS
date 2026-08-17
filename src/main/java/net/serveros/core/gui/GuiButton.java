package net.serveros.core.gui;

import org.bukkit.inventory.ItemStack;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Clickable item within a ServerOS GUI.
 */
public class GuiButton {

    private final ItemStack itemStack;
    private final Consumer<GuiContext> action;

    public GuiButton(ItemStack itemStack, Consumer<GuiContext> action) {
        this.itemStack = Objects.requireNonNull(itemStack, "itemStack cannot be null");
        this.action = action;
    }

    public static GuiButton of(ItemStack itemStack) {
        return new GuiButton(itemStack, null);
    }

    public static GuiButton of(ItemStack itemStack, Consumer<GuiContext> action) {
        return new GuiButton(itemStack, action);
    }

    public ItemStack getItemStack() {
        return itemStack.clone();
    }

    public void handleClick(GuiContext context) {
        if (action != null) {
            action.accept(context);
        }
    }
}
