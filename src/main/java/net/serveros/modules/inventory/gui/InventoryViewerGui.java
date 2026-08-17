package net.serveros.modules.inventory.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.inventory.model.InventorySnapshot;
import net.serveros.modules.inventory.model.InventoryType;
import net.serveros.modules.inventory.model.InventoryViewMode;
import net.serveros.modules.inventory.model.PendingInventoryUpdate;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 54-slot comprehensive GUI representing an online or offline player's main inventory,
 * equipped armor, offhand, ender chest shortcut, and diagnostics.
 */
public class InventoryViewerGui extends Gui {

    private final ServerOSPlugin plugin;
    private final InventoryService inventoryService;
    private final InventorySyncService syncService;
    private final PlayerProfileService profileService;
    private final UUID targetUuid;
    private final String targetName;

    private Runnable syncCallback;

    public InventoryViewerGui(
            ServerOSPlugin plugin,
            InventoryService inventoryService,
            InventorySyncService syncService,
            PlayerProfileService profileService,
            UUID targetUuid,
            String targetName
    ) {
        super(Component.text("Inventory: " + (targetName != null ? targetName : targetUuid.toString().substring(0, 8)), NamedTextColor.DARK_AQUA), 6);
        this.plugin = plugin;
        this.inventoryService = inventoryService;
        this.syncService = syncService;
        this.profileService = profileService;
        this.targetUuid = targetUuid;
        this.targetName = targetName;
    }

    public void refresh(Player viewer) {
        build(viewer);
    }

    @Override
    public void open(Player viewer) {
        build(viewer);
        super.open(viewer);
    }

    protected void build(Player viewer) {
        Player onlineTarget = (plugin.getServer() != null) ? plugin.getServer().getPlayer(targetUuid) : null;
        boolean isOnline = onlineTarget != null && onlineTarget.isOnline();

        InventoryViewMode mode = resolveMode(viewer, isOnline);

        // Register live sync callback
        if (syncCallback == null) {
            syncCallback = () -> refresh(viewer);
            syncService.registerViewer(targetUuid, syncCallback);
        }

        if (isOnline) {
            buildOnlineInventory(viewer, onlineTarget, mode);
        } else {
            buildOfflineInventory(viewer, mode);
        }
    }

    private void buildOnlineInventory(Player viewer, Player target, InventoryViewMode mode) {
        // Main Inventory Slots (0..35)
        for (int i = 0; i < 36; i++) {
            final int slot = i;
            ItemStack item = target.getInventory().getItem(slot);
            ItemStack displayItem = (item != null && !item.getType().isAir()) ? item.clone() : new ItemStack(Material.AIR);

            setButton(slot, GuiButton.of(displayItem, ctx -> {
                if (mode == InventoryViewMode.READ_ONLY || !viewer.hasPermission("serveros.inventory.edit")) {
                    plugin.getMessageService().send(viewer, "inventory.read-only-error");
                    return;
                }

                ItemStack cursor = viewer.getItemOnCursor();
                ItemStack current = target.getInventory().getItem(slot);

                target.getInventory().setItem(slot, cursor.clone());
                viewer.setItemOnCursor(current != null ? current.clone() : new ItemStack(Material.AIR));

                syncService.notifyTargetInventoryChanged(targetUuid);
            }));
        }

        // Armor Slots (36..39)
        ItemStack[] armor = new ItemStack[]{
                target.getInventory().getHelmet(),
                target.getInventory().getChestplate(),
                target.getInventory().getLeggings(),
                target.getInventory().getBoots()
        };

        for (int a = 0; a < 4; a++) {
            final int armorIndex = a;
            final int guiSlot = 36 + a;
            ItemStack piece = armor[a];
            ItemStack displayPiece = (piece != null && !piece.getType().isAir()) ? piece.clone() : getArmorPlaceholder(a);

            setButton(guiSlot, GuiButton.of(displayPiece, ctx -> {
                if (mode == InventoryViewMode.READ_ONLY || !viewer.hasPermission("serveros.inventory.armor.edit")) {
                    plugin.getMessageService().send(viewer, "inventory.read-only-error");
                    return;
                }

                ItemStack cursor = viewer.getItemOnCursor();
                inventoryService.setItemInSlot(target, InventoryType.ARMOR, armorIndex, cursor.clone());
                viewer.setItemOnCursor(piece != null ? piece.clone() : new ItemStack(Material.AIR));

                syncService.notifyTargetInventoryChanged(targetUuid);
            }));
        }

        // Offhand Slot (40)
        ItemStack offhand = target.getInventory().getItemInOffHand();
        ItemStack displayOffhand = (offhand != null && !offhand.getType().isAir()) ? offhand.clone() : new ItemStack(Material.SHIELD);
        setButton(40, GuiButton.of(displayOffhand, ctx -> {
            if (mode == InventoryViewMode.READ_ONLY || !viewer.hasPermission("serveros.inventory.offhand.edit")) {
                plugin.getMessageService().send(viewer, "inventory.read-only-error");
                return;
            }

            ItemStack cursor = viewer.getItemOnCursor();
            target.getInventory().setItemInOffHand(cursor.clone());
            viewer.setItemOnCursor(offhand != null ? offhand.clone() : new ItemStack(Material.AIR));

            syncService.notifyTargetInventoryChanged(targetUuid);
        }));

        buildControls(viewer, mode, true, 0L, target.getHealth(), target.getFoodLevel(), target.getLevel(), target.getExp());
    }

    private void buildOfflineInventory(Player viewer, InventoryViewMode mode) {
        inventoryService.loadSnapshot(targetUuid, targetName).thenAccept(optSnapshot -> {
            if (plugin.getServer() != null) {
                plugin.getServer().getScheduler().runTask(plugin, () -> renderOfflineData(viewer, mode, optSnapshot.orElse(null)));
            } else {
                renderOfflineData(viewer, mode, optSnapshot.orElse(null));
            }
        });
    }

    private void renderOfflineData(Player viewer, InventoryViewMode mode, InventorySnapshot snapshot) {
        if (snapshot != null) {
            ItemStack[] mainItems = snapshot.getMainItems();
            ItemStack[] armorItems = snapshot.getArmorItems();
            ItemStack offhandItem = snapshot.getOffhandItem();

            // Main items (0..35)
            for (int i = 0; i < 36; i++) {
                final int slot = i;
                ItemStack item = (i < mainItems.length) ? mainItems[i] : null;
                ItemStack displayItem = (item != null && !item.getType().isAir()) ? item.clone() : new ItemStack(Material.AIR);

                setButton(slot, GuiButton.of(displayItem, ctx -> {
                    if (mode == InventoryViewMode.READ_ONLY || mode == InventoryViewMode.LEGACY_READ_ONLY) {
                        plugin.getMessageService().send(viewer, "inventory.read-only-error");
                        return;
                    }

                    ItemStack cursor = viewer.getItemOnCursor();
                    byte[] expectedBytes = (displayItem != null && !displayItem.getType().isAir()) ?
                            displayItem.serializeAsBytes() : new byte[0];
                    byte[] requestedBytes = (cursor != null && !cursor.getType().isAir()) ?
                            cursor.serializeAsBytes() : new byte[0];

                    PendingInventoryUpdate update = PendingInventoryUpdate.create(
                            targetUuid,
                            InventoryType.MAIN,
                            slot,
                            expectedBytes,
                            requestedBytes,
                            viewer.getUniqueId(),
                            viewer.getName(),
                            snapshot.snapshotVersion()
                    );

                    inventoryService.queueOfflineUpdate(update);
                    plugin.getMessageService().send(viewer, "inventory.offline-update-queued");
                }));
            }

            // Armor items (36..39)
            for (int a = 0; a < 4; a++) {
                final int armorIndex = a;
                final int guiSlot = 36 + a;
                ItemStack piece = (a < armorItems.length) ? armorItems[a] : null;
                ItemStack displayPiece = (piece != null && !piece.getType().isAir()) ? piece.clone() : getArmorPlaceholder(a);

                setButton(guiSlot, GuiButton.of(displayPiece, ctx -> {
                    if (mode == InventoryViewMode.READ_ONLY || mode == InventoryViewMode.LEGACY_READ_ONLY) {
                        plugin.getMessageService().send(viewer, "inventory.read-only-error");
                        return;
                    }

                    ItemStack cursor = viewer.getItemOnCursor();
                    byte[] expectedBytes = (piece != null && !piece.getType().isAir()) ?
                            piece.serializeAsBytes() : new byte[0];
                    byte[] requestedBytes = (cursor != null && !cursor.getType().isAir()) ?
                            cursor.serializeAsBytes() : new byte[0];

                    PendingInventoryUpdate update = PendingInventoryUpdate.create(
                            targetUuid,
                            InventoryType.ARMOR,
                            armorIndex,
                            expectedBytes,
                            requestedBytes,
                            viewer.getUniqueId(),
                            viewer.getName(),
                            snapshot.snapshotVersion()
                    );

                    inventoryService.queueOfflineUpdate(update);
                    plugin.getMessageService().send(viewer, "inventory.offline-update-queued");
                }));
            }

            // Offhand (40)
            ItemStack displayOffhand = (offhandItem != null && !offhandItem.getType().isAir()) ? offhandItem.clone() : new ItemStack(Material.SHIELD);
            setButton(40, GuiButton.of(displayOffhand, ctx -> {
                if (mode == InventoryViewMode.READ_ONLY || mode == InventoryViewMode.LEGACY_READ_ONLY) {
                    plugin.getMessageService().send(viewer, "inventory.read-only-error");
                    return;
                }

                ItemStack cursor = viewer.getItemOnCursor();
                byte[] expectedBytes = (offhandItem != null && !offhandItem.getType().isAir()) ?
                        offhandItem.serializeAsBytes() : new byte[0];
                byte[] requestedBytes = (cursor != null && !cursor.getType().isAir()) ?
                        cursor.serializeAsBytes() : new byte[0];

                PendingInventoryUpdate update = PendingInventoryUpdate.create(
                        targetUuid,
                        InventoryType.OFFHAND,
                        0,
                        expectedBytes,
                        requestedBytes,
                        viewer.getUniqueId(),
                        viewer.getName(),
                        snapshot.snapshotVersion()
                );

                inventoryService.queueOfflineUpdate(update);
                plugin.getMessageService().send(viewer, "inventory.offline-update-queued");
            }));

            buildControls(viewer, mode, false, snapshot.snapshotTimestamp(), snapshot.health(), snapshot.foodLevel(), snapshot.level(), snapshot.exp());
        } else {
            buildControls(viewer, mode, false, 0L, 20.0, 20, 0, 0.0f);
        }
    }

    private void buildControls(
            Player viewer,
            InventoryViewMode mode,
            boolean online,
            long snapshotTimestamp,
            double health,
            int food,
            int level,
            float exp
    ) {
        // Ender Chest Shortcut (Slot 41)
        ItemStack ec = new ItemStack(Material.ENDER_CHEST);
        ec.editMeta(meta -> meta.displayName(Component.text("View Ender Chest »", NamedTextColor.LIGHT_PURPLE)));
        setButton(41, GuiButton.of(ec, ctx -> {
            cleanup();
            new EnderChestViewerGui(plugin, inventoryService, syncService, targetUuid, targetName).open(viewer);
        }));

        // Health / XP Info (Slot 42)
        ItemStack stats = new ItemStack(Material.EXPERIENCE_BOTTLE);
        stats.editMeta(meta -> {
            meta.displayName(Component.text("Player Vitals & Stats", NamedTextColor.AQUA));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Health: " + String.format("%.1f/20.0", health), NamedTextColor.RED));
            lore.add(Component.text("Food Level: " + food + "/20", NamedTextColor.GOLD));
            lore.add(Component.text("Level: " + level + " (" + String.format("%.0f%%", exp * 100) + ")", NamedTextColor.GREEN));
            meta.lore(lore);
        });
        setButton(42, GuiButton.of(stats));

        // Mode Indicator (Slot 43)
        ItemStack modeItem = new ItemStack(
                mode == InventoryViewMode.EDIT ? Material.LIME_DYE :
                        mode == InventoryViewMode.READ_ONLY ? Material.ORANGE_DYE : Material.GRAY_DYE
        );
        modeItem.editMeta(meta -> meta.displayName(Component.text(
                mode == InventoryViewMode.EDIT ? "EDIT MODE" :
                        mode == InventoryViewMode.READ_ONLY ? "READ ONLY MODE" : "LEGACY READ ONLY (Unversioned)",
                mode == InventoryViewMode.EDIT ? NamedTextColor.GREEN :
                        mode == InventoryViewMode.READ_ONLY ? NamedTextColor.GOLD : NamedTextColor.GRAY
        )));
        setButton(43, GuiButton.of(modeItem));

        // Refresh (Slot 44)
        ItemStack refresh = new ItemStack(Material.FEATHER);
        refresh.editMeta(meta -> meta.displayName(Component.text("Refresh Inventory", NamedTextColor.AQUA)));
        setButton(44, GuiButton.of(refresh, ctx -> refresh(viewer)));

        // Bottom Row Border & Navigation
        for (int s = 45; s < 54; s++) {
            setButton(s, GuiButton.of(new ItemStack(Material.BLACK_STAINED_GLASS_PANE)));
        }

        // Back Button (Slot 45)
        ItemStack back = new ItemStack(Material.ARROW);
        back.editMeta(meta -> meta.displayName(Component.text("« Player Selection", NamedTextColor.YELLOW)));
        setButton(45, GuiButton.of(back, ctx -> {
            cleanup();
            new InventoryPlayerSelectionGui(plugin, inventoryService, syncService, profileService, false).open(viewer);
        }));

        // Clear Inventory (Slot 47)
        if (viewer.hasPermission("serveros.inventory.clear")) {
            ItemStack clear = new ItemStack(Material.LAVA_BUCKET);
            clear.editMeta(meta -> meta.displayName(Component.text("Clear Inventory", NamedTextColor.RED)));
            setButton(47, GuiButton.of(clear, ctx -> {
                new ConfirmClearInventoryGui(targetName != null ? targetName : targetUuid.toString(), "Inventory", () -> {
                    Player target = (plugin.getServer() != null) ? plugin.getServer().getPlayer(targetUuid) : null;
                    if (target != null && target.isOnline()) {
                        target.getInventory().clear();
                        syncService.notifyTargetInventoryChanged(targetUuid);
                    }
                    open(viewer);
                }, () -> open(viewer)).open(viewer);
            }));
        }

        // Target Player Head (Slot 49)
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            if (plugin.getServer() != null) {
                meta.setOwningPlayer(plugin.getServer().getOfflinePlayer(targetUuid));
            }
            meta.displayName(Component.text(targetName != null ? targetName : "Player", NamedTextColor.GOLD));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(online ? "● Currently Online" : "○ Currently Offline", online ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY));
            lore.add(Component.text("UUID: " + targetUuid, NamedTextColor.DARK_GRAY));
            if (!online && snapshotTimestamp > 0) {
                lore.add(Component.text("Snapshot: " + TextUtils.formatDurationSeconds((System.currentTimeMillis() - snapshotTimestamp) / 1000.0) + " ago (Cached)", NamedTextColor.GRAY));
            }
            meta.lore(lore);
        });
        setButton(49, GuiButton.of(head));

        // Close (Slot 53)
        ItemStack close = new ItemStack(Material.BARRIER);
        close.editMeta(meta -> meta.displayName(Component.text("Close", NamedTextColor.RED)));
        setButton(53, GuiButton.of(close, ctx -> {
            cleanup();
            ctx.player().closeInventory();
        }));
    }

    private ItemStack getArmorPlaceholder(int index) {
        ItemStack pane = new ItemStack(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
        String name = switch (index) {
            case 0 -> "Empty Helmet Slot";
            case 1 -> "Empty Chestplate Slot";
            case 2 -> "Empty Leggings Slot";
            case 3 -> "Empty Boots Slot";
            default -> "Empty Armor Slot";
        };
        pane.editMeta(meta -> meta.displayName(Component.text(name, NamedTextColor.DARK_GRAY)));
        return pane;
    }

    private InventoryViewMode resolveMode(Player viewer, boolean isOnline) {
        if (isOnline) {
            return viewer.hasPermission("serveros.inventory.edit") ? InventoryViewMode.EDIT : InventoryViewMode.READ_ONLY;
        } else {
            return viewer.hasPermission("serveros.inventory.offline.edit") ? InventoryViewMode.EDIT : InventoryViewMode.READ_ONLY;
        }
    }

    private void cleanup() {
        if (syncCallback != null) {
            syncService.unregisterViewer(targetUuid, syncCallback);
            syncCallback = null;
        }
    }
}
