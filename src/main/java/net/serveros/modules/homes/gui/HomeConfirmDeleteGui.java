package net.serveros.modules.homes.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeResult;
import net.serveros.modules.homes.service.HomeService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Confirmation modal preventing accidental home deletions from the GUI.
 */
public class HomeConfirmDeleteGui {

    private final ServerOSPlugin plugin;
    private final HomeService homeService;
    private final HomesGui parentGui;

    public HomeConfirmDeleteGui(ServerOSPlugin plugin, HomeService homeService, HomesGui parentGui) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.homeService = Objects.requireNonNull(homeService, "homeService cannot be null");
        this.parentGui = Objects.requireNonNull(parentGui, "parentGui cannot be null");
    }

    public void open(Player viewer, UUID targetUuid, Home home, int parentPage) {
        Component title = Component.text("Delete Home: " + home.name() + "?", NamedTextColor.DARK_RED);
        Gui gui = new Gui(title, 3);

        // Center preview item (slot 13)
        ItemStack infoItem = new ItemStack(Material.RED_BED);
        ItemMeta infoMeta = infoItem.getItemMeta();
        if (infoMeta != null) {
            infoMeta.displayName(Component.text("Delete: " + home.name(), NamedTextColor.RED));
            infoMeta.lore(List.of(
                    Component.text("World: " + home.worldName(), NamedTextColor.GRAY),
                    Component.text(String.format("Coords: %.1f, %.1f, %.1f", home.x(), home.y(), home.z()), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("This action cannot be undone!", NamedTextColor.DARK_RED)
            ));
            infoItem.setItemMeta(infoMeta);
        }
        gui.setButton(13, GuiButton.of(infoItem));

        // Confirm button (slot 11)
        ItemStack confirmItem = new ItemStack(Material.LIME_CONCRETE);
        ItemMeta confirmMeta = confirmItem.getItemMeta();
        if (confirmMeta != null) {
            confirmMeta.displayName(Component.text("✔ Confirm Deletion", NamedTextColor.GREEN));
            confirmMeta.lore(List.of(Component.text("Click to permanently delete this home.", NamedTextColor.GRAY)));
            confirmItem.setItemMeta(confirmMeta);
        }
        gui.setButton(11, GuiButton.of(confirmItem, ctx -> {
            homeService.deleteHome(targetUuid, home.name()).thenAccept(result -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (result == HomeResult.SUCCESS) {
                        plugin.getMessageService().send(viewer, "homes.deleted-success", PlaceholderRegistry.of("home", home.name()));
                    } else {
                        plugin.getMessageService().send(viewer, "homes.delete-failed", PlaceholderRegistry.of("home", home.name()));
                    }
                    parentGui.open(viewer, targetUuid, parentPage);
                });
            });
        }));

        // Cancel button (slot 15)
        ItemStack cancelItem = new ItemStack(Material.RED_CONCRETE);
        ItemMeta cancelMeta = cancelItem.getItemMeta();
        if (cancelMeta != null) {
            cancelMeta.displayName(Component.text("✖ Cancel", NamedTextColor.RED));
            cancelMeta.lore(List.of(Component.text("Return back to your homes list.", NamedTextColor.GRAY)));
            cancelItem.setItemMeta(cancelMeta);
        }
        gui.setButton(15, GuiButton.of(cancelItem, ctx -> parentGui.open(viewer, targetUuid, parentPage)));

        plugin.getGuiService().openGui(viewer, gui);
    }
}
