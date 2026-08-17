package net.serveros.modules.players.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reusable modal confirmation dialog for destructive or administrative player actions.
 */
public class ConfirmActionGui {

    private final ServerOSPlugin plugin;

    public ConfirmActionGui(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void open(
            Player viewer,
            String actionTitle,
            String targetName,
            String details,
            Runnable onConfirm,
            Runnable onCancel
    ) {
        Component title = Component.text(actionTitle, NamedTextColor.DARK_RED);
        Gui gui = new Gui(title, 3);

        // Slot 11: Confirm Action (Red Concrete)
        ItemStack confirm = createItem(
                Material.RED_CONCRETE,
                "<red><bold>✔ Confirm " + actionTitle + "</bold></red>",
                "<gray>Target: <white>" + targetName + "</white></gray>",
                "<gray>Details: <white>" + details + "</white></gray>",
                "",
                "<dark_red>Click to execute action immediately.</dark_red>"
        );
        gui.setButton(11, GuiButton.of(confirm, ctx -> {
            viewer.closeInventory();
            if (onConfirm != null) {
                onConfirm.run();
            }
        }));

        // Slot 15: Cancel Action (Lime Concrete)
        ItemStack cancel = createItem(
                Material.LIME_CONCRETE,
                "<green><bold>✖ Cancel</bold></green>",
                "<gray>Return safely without applying changes.</gray>"
        );
        gui.setButton(15, GuiButton.of(cancel, ctx -> {
            if (onCancel != null) {
                onCancel.run();
            } else {
                viewer.closeInventory();
            }
        }));

        plugin.getGuiService().openGui(viewer, gui);
    }

    private ItemStack createItem(Material material, String nameMiniMessage, String... loreMiniMessages) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parseRaw(nameMiniMessage));
            if (loreMiniMessages != null && loreMiniMessages.length > 0) {
                List<Component> lore = new ArrayList<>();
                for (String line : loreMiniMessages) {
                    if (line.isEmpty()) {
                        lore.add(Component.empty());
                    } else {
                        lore.add(plugin.getMessageService().parseRaw(line));
                    }
                }
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
