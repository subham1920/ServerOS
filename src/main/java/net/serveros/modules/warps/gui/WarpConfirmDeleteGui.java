package net.serveros.modules.warps.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpResult;
import net.serveros.modules.warps.service.WarpService;
import net.serveros.modules.warps.service.WarpTeleportService;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Modal confirmation dialog protecting against accidental warp deletion.
 */
public class WarpConfirmDeleteGui {

    private final ServerOSPlugin plugin;
    private final WarpService warpService;
    private final WarpTeleportService teleportService;
    private WarpsGui warpsGui;
    private WarpEditGui editGui;

    public WarpConfirmDeleteGui(ServerOSPlugin plugin, WarpService warpService, WarpTeleportService teleportService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.warpService = Objects.requireNonNull(warpService, "warpService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
    }

    public void init(WarpsGui warpsGui, WarpEditGui editGui) {
        this.warpsGui = Objects.requireNonNull(warpsGui, "warpsGui cannot be null");
        this.editGui = Objects.requireNonNull(editGui, "editGui cannot be null");
    }

    public void open(Player player, Warp warp) {
        Component title = Component.text("Delete Warp: " + warp.name() + "?", NamedTextColor.DARK_RED);
        Gui gui = new Gui(title, 3);

        // Slot 11: Confirm Delete (Red Concrete)
        ItemStack confirm = createItem(
                Material.RED_CONCRETE,
                "<red><bold>✔ Confirm Delete</bold></red>",
                "<gray>Warp: <white>" + warp.name() + "</white></gray>",
                "",
                "<dark_red>This action cannot be undone!</dark_red>"
        );
        gui.setButton(11, GuiButton.of(confirm, ctx -> {
            warpService.deleteWarp(warp.getNormalizedName()).thenAccept(result -> {
                if (result == WarpResult.SUCCESS) {
                    teleportService.playSound(player, "warp-deleted", Sound.BLOCK_DISPENSER_FAIL);
                    plugin.getMessageService().send(player, "warps.deleted-success", PlaceholderRegistry.of("warp", warp.name()));
                } else {
                    plugin.getMessageService().send(player, "warps.delete-failed", PlaceholderRegistry.of("warp", warp.name()));
                }
                warpsGui.open(player, 0);
            });
        }));

        // Slot 15: Cancel (Lime Concrete)
        ItemStack cancel = createItem(
                Material.LIME_CONCRETE,
                "<green><bold>✖ Cancel</bold></green>",
                "<gray>Return to warp settings safely.</gray>"
        );
        gui.setButton(15, GuiButton.of(cancel, ctx -> editGui.open(player, warp)));

        plugin.getGuiService().openGui(player, gui);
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
