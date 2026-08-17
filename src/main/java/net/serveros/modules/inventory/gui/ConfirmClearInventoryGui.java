package net.serveros.modules.inventory.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Modal confirmation GUI before executing a destructive inventory clear action.
 */
public class ConfirmClearInventoryGui extends Gui {

    private final String targetName;
    private final String inventoryTypeName;
    private final Runnable onConfirm;
    private final Runnable onCancel;

    public ConfirmClearInventoryGui(
            String targetName,
            String inventoryTypeName,
            Runnable onConfirm,
            Runnable onCancel
    ) {
        super(Component.text("Confirm Clear " + inventoryTypeName, NamedTextColor.DARK_RED), 3);
        this.targetName = targetName;
        this.inventoryTypeName = inventoryTypeName;
        this.onConfirm = onConfirm;
        this.onCancel = onCancel;
    }

    @Override
    public void open(Player player) {
        build(player);
        super.open(player);
    }

    protected void build(Player player) {
        fill(GuiButton.of(new ItemStack(Material.GRAY_STAINED_GLASS_PANE)));

        // Info Icon
        ItemStack info = new ItemStack(Material.LAVA_BUCKET);
        info.editMeta(meta -> {
            meta.displayName(Component.text("Clear " + inventoryTypeName + " for " + targetName, NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("This will permanently remove all items", NamedTextColor.GRAY),
                    Component.text("from the target player's " + inventoryTypeName.toLowerCase() + ".", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("This action cannot be undone!", NamedTextColor.DARK_RED)
            ));
        });
        setButton(13, GuiButton.of(info));

        // Confirm Button (Slot 11)
        ItemStack confirm = new ItemStack(Material.RED_TERRACOTTA);
        confirm.editMeta(meta -> meta.displayName(Component.text("✔ CONFIRM CLEAR", NamedTextColor.RED)));
        setButton(11, GuiButton.of(confirm, ctx -> {
            if (onConfirm != null) onConfirm.run();
        }));

        // Cancel Button (Slot 15)
        ItemStack cancel = new ItemStack(Material.GREEN_TERRACOTTA);
        cancel.editMeta(meta -> meta.displayName(Component.text("✖ CANCEL", NamedTextColor.GREEN)));
        setButton(15, GuiButton.of(cancel, ctx -> {
            if (onCancel != null) onCancel.run();
        }));
    }
}
