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
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 36-slot GUI representing a target player's 27-slot Ender Chest plus administrative control bar.
 */
public class EnderChestViewerGui extends Gui {

    private final ServerOSPlugin plugin;
    private final InventoryService inventoryService;
    private final InventorySyncService syncService;
    private final UUID targetUuid;
    private final String targetName;

    private Runnable syncCallback;

    public EnderChestViewerGui(
            ServerOSPlugin plugin,
            InventoryService inventoryService,
            InventorySyncService syncService,
            UUID targetUuid,
            String targetName
    ) {
        super(Component.text("Ender Chest: " + (targetName != null ? targetName : targetUuid.toString().substring(0, 8)), NamedTextColor.DARK_PURPLE), 4);
        this.plugin = plugin;
        this.inventoryService = inventoryService;
        this.syncService = syncService;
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
            buildOnlineEnderChest(viewer, onlineTarget, mode);
        } else {
            buildOfflineEnderChest(viewer, mode);
        }
    }

    private void buildOnlineEnderChest(Player viewer, Player target, InventoryViewMode mode) {
        for (int i = 0; i < 27; i++) {
            final int slot = i;
            ItemStack item = target.getEnderChest().getItem(slot);
            ItemStack displayItem = (item != null && !item.getType().isAir()) ? item.clone() : new ItemStack(Material.AIR);

            setButton(slot, GuiButton.of(displayItem, ctx -> {
                if (mode == InventoryViewMode.READ_ONLY) {
                    plugin.getMessageService().send(viewer, "inventory.read-only-error");
                    return;
                }

                ItemStack cursor = viewer.getItemOnCursor();
                ItemStack current = target.getEnderChest().getItem(slot);

                target.getEnderChest().setItem(slot, cursor.clone());
                viewer.setItemOnCursor(current != null ? current.clone() : new ItemStack(Material.AIR));

                syncService.notifyTargetInventoryChanged(targetUuid);
            }));
        }

        buildControls(viewer, mode, true, 0L);
    }

    private void buildOfflineEnderChest(Player viewer, InventoryViewMode mode) {
        inventoryService.loadSnapshot(targetUuid, targetName).thenAccept(optSnapshot -> {
            if (plugin.getServer() != null) {
                plugin.getServer().getScheduler().runTask(plugin, () -> renderOfflineEnderData(viewer, mode, optSnapshot.orElse(null)));
            } else {
                renderOfflineEnderData(viewer, mode, optSnapshot.orElse(null));
            }
        });
    }

    private void renderOfflineEnderData(Player viewer, InventoryViewMode mode, InventorySnapshot snapshot) {
        if (snapshot != null) {
            ItemStack[] items = snapshot.getEnderChestItems();

            for (int i = 0; i < 27; i++) {
                final int slot = i;
                ItemStack item = (i < items.length) ? items[i] : null;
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
                            InventoryType.ENDER_CHEST,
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

            buildControls(viewer, mode, false, snapshot.snapshotTimestamp());
        } else {
            buildControls(viewer, mode, false, 0L);
        }
    }

    private void buildControls(Player viewer, InventoryViewMode mode, boolean online, long snapshotTimestamp) {
        // Control Bar (Slots 27..35)
        for (int s = 27; s < 36; s++) {
            setButton(s, GuiButton.of(new ItemStack(Material.BLACK_STAINED_GLASS_PANE)));
        }

        // Back Button (Slot 27)
        ItemStack back = new ItemStack(Material.ARROW);
        back.editMeta(meta -> meta.displayName(Component.text("« Back to Main Inventory", NamedTextColor.YELLOW)));
        setButton(27, GuiButton.of(back, ctx -> {
            cleanup();
            new InventoryViewerGui(plugin, inventoryService, syncService, null, targetUuid, targetName).open(viewer);
        }));

        // Clear Ender Chest Button (Slot 29)
        if (viewer.hasPermission("serveros.inventory.clear")) {
            ItemStack clear = new ItemStack(Material.LAVA_BUCKET);
            clear.editMeta(meta -> meta.displayName(Component.text("Clear Ender Chest", NamedTextColor.RED)));
            setButton(29, GuiButton.of(clear, ctx -> {
                new ConfirmClearInventoryGui(targetName != null ? targetName : targetUuid.toString(), "Ender Chest", () -> {
                    Player target = (plugin.getServer() != null) ? plugin.getServer().getPlayer(targetUuid) : null;
                    if (target != null && target.isOnline()) {
                        target.getEnderChest().clear();
                        syncService.notifyTargetInventoryChanged(targetUuid);
                    }
                    open(viewer);
                }, () -> open(viewer)).open(viewer);
            }));
        }

        // Player Head (Slot 31)
        ItemStack head = new ItemStack(Material.PLAYER_HEAD);
        head.editMeta(SkullMeta.class, meta -> {
            if (plugin.getServer() != null) {
                meta.setOwningPlayer(plugin.getServer().getOfflinePlayer(targetUuid));
            }
            meta.displayName(Component.text(targetName != null ? targetName : "Player", NamedTextColor.GOLD));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(online ? "● Online" : "○ Offline", online ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY));
            if (!online && snapshotTimestamp > 0) {
                lore.add(Component.text("Snapshot: " + TextUtils.formatDurationSeconds((System.currentTimeMillis() - snapshotTimestamp) / 1000.0) + " ago", NamedTextColor.GRAY));
            }
            meta.lore(lore);
        });
        setButton(31, GuiButton.of(head));

        // Mode Indicator (Slot 33)
        ItemStack modeItem = new ItemStack(mode == InventoryViewMode.EDIT ? Material.LIME_DYE : Material.ORANGE_DYE);
        modeItem.editMeta(meta -> meta.displayName(Component.text(
                mode == InventoryViewMode.EDIT ? "EDIT MODE" : "READ ONLY MODE",
                mode == InventoryViewMode.EDIT ? NamedTextColor.GREEN : NamedTextColor.GOLD
        )));
        setButton(33, GuiButton.of(modeItem));

        // Close Button (Slot 35)
        ItemStack close = new ItemStack(Material.BARRIER);
        close.editMeta(meta -> meta.displayName(Component.text("Close", NamedTextColor.RED)));
        setButton(35, GuiButton.of(close, ctx -> {
            cleanup();
            ctx.player().closeInventory();
        }));
    }

    private InventoryViewMode resolveMode(Player viewer, boolean isOnline) {
        if (isOnline) {
            return viewer.hasPermission("serveros.inventory.ender.edit") ? InventoryViewMode.EDIT : InventoryViewMode.READ_ONLY;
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
