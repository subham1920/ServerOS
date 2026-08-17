package net.serveros.modules.spawn.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.spawn.model.SpawnResult;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.List;
import java.util.Objects;

/**
 * 27-slot modal confirmation GUI for resetting / deleting configured spawn points.
 */
public class SpawnConfirmResetGui {

    private final ServerOSPlugin plugin;
    private final SpawnService spawnService;

    public SpawnConfirmResetGui(ServerOSPlugin plugin, SpawnService spawnService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
    }

    public void open(Player player, String spawnKey, String displayName, Runnable onComplete) {
        if (player == null || !player.isOnline()) return;

        Gui gui = new Gui(Component.text("Confirm Reset: " + displayName, NamedTextColor.DARK_RED, TextDecoration.BOLD), 3);
        fillBorder(gui);

        // Slot 11: Confirm Reset (Red Concrete)
        ItemStack confirmItem = new ItemStack(Material.RED_CONCRETE);
        ItemMeta confirmMeta = confirmItem.getItemMeta();
        confirmMeta.displayName(Component.text("Confirm Reset", NamedTextColor.RED, TextDecoration.BOLD));
        confirmMeta.lore(List.of(
                Component.empty(),
                Component.text("This will permanently delete ", NamedTextColor.GRAY)
                        .append(Component.text(displayName, NamedTextColor.WHITE)),
                Component.text("and revert to default behavior.", NamedTextColor.GRAY),
                Component.empty(),
                Component.text("Click to proceed with deletion.", NamedTextColor.RED)
        ));
        confirmItem.setItemMeta(confirmMeta);

        gui.setButton(11, new GuiButton(confirmItem, ctx -> {
            spawnService.resetSpawn(spawnKey).thenAccept(res -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (res == SpawnResult.SUCCESS) {
                        plugin.getMessageService().send(player, "spawn.reset.generic-success");
                    }
                    if (onComplete != null) {
                        onComplete.run();
                    } else {
                        player.closeInventory();
                    }
                });
            });
        }));

        // Slot 15: Cancel (Green Concrete)
        ItemStack cancelItem = new ItemStack(Material.LIME_CONCRETE);
        ItemMeta cancelMeta = cancelItem.getItemMeta();
        cancelMeta.displayName(Component.text("Cancel", NamedTextColor.GREEN, TextDecoration.BOLD));
        cancelMeta.lore(List.of(
                Component.empty(),
                Component.text("Keep existing spawn configuration.", NamedTextColor.GRAY)
        ));
        cancelItem.setItemMeta(cancelMeta);

        gui.setButton(15, new GuiButton(cancelItem, ctx -> {
            if (onComplete != null) {
                onComplete.run();
            } else {
                player.closeInventory();
            }
        }));

        gui.open(player);
    }

    private void fillBorder(Gui gui) {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        meta.displayName(Component.empty());
        pane.setItemMeta(meta);
        GuiButton border = new GuiButton(pane, ctx -> {});
        gui.fillBorder(border);
    }
}
