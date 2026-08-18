package net.serveros.core.gui;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.util.SoundUtils;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Standardized 27-slot confirmation modal dialog helper.
 * Provides consistent green-confirm and red-cancel layouts across ServerOS modules.
 */
public class ConfirmModalGui {

    private final ServerOSPlugin plugin;

    public ConfirmModalGui(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    /**
     * Opens a standard confirmation modal for a player.
     *
     * @param player      Target player
     * @param title       Modal title component
     * @param confirmName Name on the confirm button
     * @param confirmLore Lore on the confirm button
     * @param cancelName  Name on the cancel button
     * @param cancelLore  Lore on the cancel button
     * @param onConfirm   Callback executed when player confirms
     * @param onCancel    Callback executed when player cancels
     */
    public void open(
            Player player,
            Component title,
            Component confirmName,
            List<Component> confirmLore,
            Component cancelName,
            List<Component> cancelLore,
            Consumer<Player> onConfirm,
            Consumer<Player> onCancel
    ) {
        if (player == null || !player.isOnline()) return;

        Gui gui = new Gui(title, 3);

        // Confirm Button (Slot 11)
        ItemStack confirmItem = new ItemStack(Material.LIME_WOOL);
        ItemMeta confirmMeta = confirmItem.getItemMeta();
        if (confirmMeta != null) {
            confirmMeta.displayName(confirmName);
            if (confirmLore != null && !confirmLore.isEmpty()) {
                confirmMeta.lore(confirmLore);
            }
            confirmItem.setItemMeta(confirmMeta);
        }
        gui.setButton(11, GuiButton.of(confirmItem, ctx -> {
            SoundUtils.playSound(ctx.player(), "BLOCK_NOTE_BLOCK_PLING", 1.0f, 1.5f);
            if (onConfirm != null) {
                onConfirm.accept(ctx.player());
            }
        }));

        // Cancel Button (Slot 15)
        ItemStack cancelItem = new ItemStack(Material.RED_WOOL);
        ItemMeta cancelMeta = cancelItem.getItemMeta();
        if (cancelMeta != null) {
            cancelMeta.displayName(cancelName);
            if (cancelLore != null && !cancelLore.isEmpty()) {
                cancelMeta.lore(cancelLore);
            }
            cancelItem.setItemMeta(cancelMeta);
        }
        gui.setButton(15, GuiButton.of(cancelItem, ctx -> {
            SoundUtils.playSound(ctx.player(), "UI_BUTTON_CLICK", 1.0f, 1.0f);
            if (onCancel != null) {
                onCancel.accept(ctx.player());
            } else {
                ctx.player().closeInventory();
            }
        }));

        // Border Filler
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fMeta = filler.getItemMeta();
        if (fMeta != null) {
            fMeta.displayName(Component.empty());
            filler.setItemMeta(fMeta);
        }
        gui.fillBorder(GuiButton.of(filler));

        gui.open(player);
    }
}
