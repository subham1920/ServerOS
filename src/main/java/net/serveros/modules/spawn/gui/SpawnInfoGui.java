package net.serveros.modules.spawn.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.spawn.service.SpawnService;
import net.serveros.modules.spawn.service.SpawnTeleportService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * 27-slot player-facing information GUI showing active spawn details and quick teleport option.
 */
public class SpawnInfoGui {

    private final ServerOSPlugin plugin;
    private final SpawnService spawnService;
    private final SpawnTeleportService teleportService;

    public SpawnInfoGui(ServerOSPlugin plugin, SpawnService spawnService, SpawnTeleportService teleportService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
    }

    public void open(Player player) {
        if (player == null || !player.isOnline()) return;

        var resolved = spawnService.resolveSpawn(player, null, false);

        Gui gui = new Gui(Component.text("Spawn Information", NamedTextColor.DARK_AQUA, TextDecoration.BOLD), 3);
        fillBorder(gui);

        // Slot 11: Spawn Info Item
        ItemStack infoItem = new ItemStack(Material.COMPASS);
        ItemMeta infoMeta = infoItem.getItemMeta();
        infoMeta.displayName(Component.text("Resolved Spawn Destination", NamedTextColor.GOLD, TextDecoration.BOLD));

        List<Component> lore = new ArrayList<>();
        lore.add(Component.empty());
        lore.add(Component.text("Spawn Type: ", NamedTextColor.GRAY)
                .append(Component.text(resolved.type().name(), NamedTextColor.YELLOW)));

        if (resolved.location() != null && resolved.location().getWorld() != null) {
            lore.add(Component.text("World: ", NamedTextColor.GRAY)
                    .append(Component.text(resolved.location().getWorld().getName(), NamedTextColor.WHITE)));
            lore.add(Component.text(String.format("Coordinates: %.1f / %.1f / %.1f",
                    resolved.location().getX(), resolved.location().getY(), resolved.location().getZ()), NamedTextColor.WHITE));
            lore.add(Component.text(String.format("Yaw / Pitch: %.1f / %.1f",
                    resolved.location().getYaw(), resolved.location().getPitch()), NamedTextColor.DARK_GRAY));
        } else {
            lore.add(Component.text("World: ", NamedTextColor.GRAY).append(Component.text("UNAVAILABLE", NamedTextColor.RED)));
        }

        lore.add(Component.text("Safety Status: ", NamedTextColor.GRAY)
                .append(Component.text(resolved.safetyStatus().name(), resolved.safetyStatus().isSafe() ? NamedTextColor.GREEN : NamedTextColor.RED)));
        lore.add(Component.text("Routing Mode: ", NamedTextColor.GRAY)
                .append(Component.text(spawnService.getRoutingMode().name(), NamedTextColor.AQUA)));

        infoMeta.lore(lore);
        infoItem.setItemMeta(infoMeta);
        gui.setButton(11, new GuiButton(infoItem, ctx -> {}));

        // Slot 15: Quick Teleport Button
        ItemStack tpItem = new ItemStack(resolved.isTeleportable() ? Material.ENDER_PEARL : Material.BARRIER);
        ItemMeta tpMeta = tpItem.getItemMeta();
        if (resolved.isTeleportable()) {
            tpMeta.displayName(Component.text("Teleport to Spawn", NamedTextColor.GREEN, TextDecoration.BOLD));
            tpMeta.lore(List.of(
                    Component.empty(),
                    Component.text("Click to start teleportation warmup.", NamedTextColor.GRAY)
            ));
        } else {
            tpMeta.displayName(Component.text("Spawn Unavailable", NamedTextColor.RED, TextDecoration.BOLD));
            tpMeta.lore(List.of(
                    Component.empty(),
                    Component.text("Destination is currently unsafe or world is missing.", NamedTextColor.GRAY)
            ));
        }
        tpItem.setItemMeta(tpMeta);

        gui.setButton(15, new GuiButton(tpItem, ctx -> {
            if (resolved.isTeleportable()) {
                player.closeInventory();
                teleportService.startTeleport(player, resolved.location(), resolved.type(), resolved.type().name() + " Spawn");
            }
        }));

        // Slot 22: Close
        ItemStack closeItem = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeItem.getItemMeta();
        closeMeta.displayName(Component.text("Close Menu", NamedTextColor.RED, TextDecoration.BOLD));
        closeItem.setItemMeta(closeMeta);
        gui.setButton(22, new GuiButton(closeItem, ctx -> player.closeInventory()));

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
