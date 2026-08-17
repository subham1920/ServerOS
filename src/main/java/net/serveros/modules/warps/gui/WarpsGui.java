package net.serveros.modules.warps.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpStatus;
import net.serveros.modules.warps.service.WarpService;
import net.serveros.modules.warps.service.WarpTeleportService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Paginated 54-slot GUI displaying server warps with status indicators and teleport/management actions.
 */
public class WarpsGui {

    private static final List<Integer> CONTENT_SLOTS = List.of(
            0, 1, 2, 3, 4, 5, 6, 7, 8,
            9, 10, 11, 12, 13, 14, 15, 16, 17,
            18, 19, 20, 21, 22, 23, 24, 25, 26,
            27, 28, 29, 30, 31, 32, 33, 34, 35,
            36, 37, 38, 39, 40, 41, 42, 43, 44
    );

    private final ServerOSPlugin plugin;
    private final WarpService warpService;
    private final WarpTeleportService teleportService;
    private final WarpEditGui editGui;
    private final WarpCreationPrompt creationPrompt;

    public WarpsGui(
            ServerOSPlugin plugin,
            WarpService warpService,
            WarpTeleportService teleportService,
            WarpEditGui editGui,
            WarpCreationPrompt creationPrompt
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.warpService = Objects.requireNonNull(warpService, "warpService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.editGui = Objects.requireNonNull(editGui, "editGui cannot be null");
        this.creationPrompt = Objects.requireNonNull(creationPrompt, "creationPrompt cannot be null");
    }

    public void open(Player viewer, int page) {
        List<Warp> warps = warpService.getAccessibleWarps(viewer);

        int pageSize = CONTENT_SLOTS.size();
        int total = warps.size();
        int totalPages = Math.max(1, (int) Math.ceil((double) total / pageSize));
        int currentPage = Math.max(0, Math.min(page, totalPages - 1));

        Component title = Component.text("Server Warps (" + (currentPage + 1) + "/" + totalPages + ")", NamedTextColor.DARK_AQUA);
        Gui gui = new Gui(title, 6);

        int startIndex = currentPage * pageSize;
        int endIndex = Math.min(startIndex + pageSize, total);

        boolean canEdit = plugin.getPermissionService().hasPermission(viewer, "serveros.warps.edit") ||
                plugin.getPermissionService().hasPermission(viewer, "serveros.warps.admin") ||
                viewer.isOp();

        for (int i = startIndex; i < endIndex; i++) {
            Warp warp = warps.get(i);
            int slot = CONTENT_SLOTS.get(i - startIndex);

            WarpStatus status = teleportService.evaluateWarpStatus(viewer, warp);
            ItemStack item = createWarpItem(viewer, warp, status, canEdit);

            gui.setButton(slot, GuiButton.of(item, ctx -> {
                if (ctx.clickType().isRightClick() && canEdit) {
                    editGui.open(viewer, warp);
                } else if (ctx.clickType().isLeftClick()) {
                    viewer.closeInventory();
                    teleportService.startTeleport(viewer, warp);
                }
            }));
        }

        // Control bar (slots 45..53)
        if (currentPage > 0) {
            ItemStack prev = createControlItem(Material.ARROW, "<aqua>« Previous Page</aqua>");
            gui.setButton(45, GuiButton.of(prev, ctx -> open(viewer, currentPage - 1)));
        }

        boolean canCreate = plugin.getPermissionService().hasPermission(viewer, "serveros.warps.create") ||
                plugin.getPermissionService().hasPermission(viewer, "serveros.warps.admin") ||
                viewer.isOp();

        if (canCreate) {
            ItemStack create = createControlItem(Material.EMERALD, "<green><bold>+ Create Warp</bold></green>", "<gray>Click to set a warp at your current location</gray>");
            gui.setButton(47, GuiButton.of(create, ctx -> {
                viewer.closeInventory();
                creationPrompt.startPrompt(viewer);
            }));
        }

        ItemStack info = createControlItem(
                Material.COMPASS,
                "<gold><bold>Warps Overview</bold></gold>",
                "<gray>Total Available: <white>" + total + "</white></gray>",
                "<gray>Page: <white>" + (currentPage + 1) + "/" + totalPages + "</white></gray>"
        );
        gui.setButton(49, GuiButton.of(info));

        ItemStack close = createControlItem(Material.BARRIER, "<red>Close Menu</red>");
        gui.setButton(48, GuiButton.of(close, ctx -> viewer.closeInventory()));

        if (currentPage < totalPages - 1) {
            ItemStack next = createControlItem(Material.ARROW, "<aqua>Next Page »</aqua>");
            gui.setButton(53, GuiButton.of(next, ctx -> open(viewer, currentPage + 1)));
        }

        plugin.getGuiService().openGui(viewer, gui);
    }

    private ItemStack createWarpItem(Player viewer, Warp warp, WarpStatus status, boolean canEdit) {
        Material material = warp.icon();
        if (status == WarpStatus.WORLD_UNAVAILABLE) {
            material = Material.BARRIER;
        } else if (!status.isTeleportable()) {
            material = Material.FIRE_CHARGE;
        }

        ItemStack item = new ItemStack(material != null ? material : Material.ENDER_PEARL);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parseRaw("<gradient:#00c6ff:#0072ff><bold>" + warp.name() + "</bold></gradient>"));

            List<Component> lore = new ArrayList<>();
            lore.add(Component.empty());

            if (!warp.description().isBlank()) {
                lore.add(plugin.getMessageService().parseRaw("<gray><i>\"" + warp.description() + "\"</i></gray>"));
                lore.add(Component.empty());
            }

            lore.add(plugin.getMessageService().parseRaw("<gray>World: <white>" + warp.worldName() + "</white></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>Position: <white>" + String.format("%.1f, %.1f, %.1f", warp.x(), warp.y(), warp.z()) + "</white></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>Created by: <white>" + warp.creatorName() + "</white></gray>"));
            lore.add(plugin.getMessageService().parseRaw("<gray>Access: " + warp.accessType().getDisplayName() + "</gray>"));
            lore.add(Component.empty());

            // Status message
            if (status == WarpStatus.AVAILABLE) {
                lore.add(plugin.getMessageService().parseRaw("<green>✔ Location Safe</green>"));
            } else if (status == WarpStatus.WORLD_UNAVAILABLE) {
                lore.add(plugin.getMessageService().parseRaw("<red>✖ World Unavailable</red>"));
            } else {
                lore.add(plugin.getMessageService().parseRaw("<gold>⚠ Destination Hazard</gold>"));
            }

            lore.add(Component.empty());
            lore.add(plugin.getMessageService().parseRaw("<aqua>▶ Left-Click to Teleport</aqua>"));
            if (canEdit) {
                lore.add(plugin.getMessageService().parseRaw("<yellow>⚙ Right-Click to Edit Warp</yellow>"));
            }

            meta.lore(lore);
            item.setItemMeta(meta);
        }
        return item;
    }

    private ItemStack createControlItem(Material material, String nameMiniMessage, String... loreMiniMessages) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(plugin.getMessageService().parseRaw(nameMiniMessage));
            if (loreMiniMessages != null && loreMiniMessages.length > 0) {
                List<Component> lore = new ArrayList<>();
                for (String line : loreMiniMessages) {
                    lore.add(plugin.getMessageService().parseRaw(line));
                }
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }
}
