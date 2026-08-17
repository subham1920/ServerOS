package net.serveros.modules.warps.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import net.serveros.modules.warps.service.WarpService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Management GUI allowing administrators and permitted editors to modify warp properties or trigger deletion.
 */
public class WarpEditGui {

    private static final List<Material> ICON_CYCLE = List.of(
            Material.ENDER_PEARL,
            Material.BEACON,
            Material.COMPASS,
            Material.DIAMOND,
            Material.NETHER_STAR,
            Material.CAMPFIRE,
            Material.GOLD_INGOT,
            Material.BOOK,
            Material.MAP,
            Material.EMERALD,
            Material.AMETHYST_SHARD,
            Material.OBSIDIAN
    );

    private final ServerOSPlugin plugin;
    private final WarpService warpService;
    private WarpConfirmDeleteGui confirmDeleteGui;
    private WarpsGui warpsGui;

    public WarpEditGui(ServerOSPlugin plugin, WarpService warpService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.warpService = Objects.requireNonNull(warpService, "warpService cannot be null");
    }

    public void init(WarpConfirmDeleteGui confirmDeleteGui, WarpsGui warpsGui) {
        this.confirmDeleteGui = Objects.requireNonNull(confirmDeleteGui, "confirmDeleteGui cannot be null");
        this.warpsGui = Objects.requireNonNull(warpsGui, "warpsGui cannot be null");
    }

    public void open(Player player, Warp warp) {
        Component title = Component.text("Edit Warp: " + warp.name(), NamedTextColor.GOLD);
        Gui gui = new Gui(title, 3);

        // Slot 10: Update Location
        ItemStack updateLoc = createButton(
                Material.ENDER_EYE,
                "<aqua><bold>Update Location</bold></aqua>",
                "<gray>Current: <white>" + String.format("%.1f, %.1f, %.1f (%s)", warp.x(), warp.y(), warp.z(), warp.worldName()) + "</white></gray>",
                "",
                "<yellow>▶ Click to set warp location to your current position</yellow>"
        );
        gui.setButton(10, GuiButton.of(updateLoc, ctx -> {
            Warp updated = warp.withLocation(player.getLocation());
            warpService.updateWarp(updated).thenAccept(res -> {
                plugin.getMessageService().send(player, "warps.edit.location-updated", PlaceholderRegistry.of("warp", warp.name()));
                open(player, updated);
            });
        }));

        // Slot 12: Change Icon
        ItemStack changeIcon = createButton(
                warp.icon(),
                "<gold><bold>Change Icon</bold></gold>",
                "<gray>Current Icon: <white>" + warp.icon().name() + "</white></gray>",
                "",
                "<yellow>▶ Left-Click to cycle next icon</yellow>",
                "<yellow>▶ Shift-Click to use item in main hand</yellow>"
        );
        gui.setButton(12, GuiButton.of(changeIcon, ctx -> {
            Material newIcon;
            if (ctx.clickType().isShiftClick()) {
                ItemStack hand = player.getInventory().getItemInMainHand();
                newIcon = (hand.getType() != Material.AIR) ? hand.getType() : Material.ENDER_PEARL;
            } else {
                int currentIndex = ICON_CYCLE.indexOf(warp.icon());
                int nextIndex = (currentIndex + 1) % ICON_CYCLE.size();
                newIcon = ICON_CYCLE.get(nextIndex);
            }

            Warp updated = warp.withMetadata(warp.description(), newIcon, warp.accessType(), warp.customPermission());
            warpService.updateWarp(updated).thenAccept(res -> open(player, updated));
        }));

        // Slot 14: Cycle Access Mode
        ItemStack cycleAccess = createButton(
                Material.NAME_TAG,
                "<light_purple><bold>Access Mode</bold></light_purple>",
                "<gray>Current: " + warp.accessType().getDisplayName() + "</gray>",
                "",
                "<yellow>▶ Click to cycle (Public -> Restricted -> Admin)</yellow>"
        );
        gui.setButton(14, GuiButton.of(cycleAccess, ctx -> {
            WarpAccessType nextMode = switch (warp.accessType()) {
                case PUBLIC -> WarpAccessType.PERMISSION_RESTRICTED;
                case PERMISSION_RESTRICTED -> WarpAccessType.ADMIN_ONLY;
                case ADMIN_ONLY -> WarpAccessType.PUBLIC;
            };

            Warp updated = warp.withMetadata(warp.description(), warp.icon(), nextMode, warp.customPermission());
            warpService.updateWarp(updated).thenAccept(res -> open(player, updated));
        }));

        // Slot 16: Delete Warp
        ItemStack delete = createButton(
                Material.TNT,
                "<red><bold>Delete Warp</bold></red>",
                "<gray>Permanently remove this warp.</gray>",
                "",
                "<red>▶ Click to open deletion confirmation</red>"
        );
        gui.setButton(16, GuiButton.of(delete, ctx -> confirmDeleteGui.open(player, warp)));

        // Slot 22: Back to Warps
        ItemStack back = createButton(Material.ARROW, "<aqua>« Back to Warps</aqua>");
        gui.setButton(22, GuiButton.of(back, ctx -> warpsGui.open(player, 0)));

        plugin.getGuiService().openGui(player, gui);
    }

    private ItemStack createButton(Material material, String nameMiniMessage, String... loreMiniMessages) {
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
