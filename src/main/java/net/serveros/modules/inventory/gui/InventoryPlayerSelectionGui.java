package net.serveros.modules.inventory.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 54-slot paginated GUI for selecting an online or offline player to inspect.
 */
public class InventoryPlayerSelectionGui extends Gui {

    private final ServerOSPlugin plugin;
    private final InventoryService inventoryService;
    private final InventorySyncService syncService;
    private final PlayerProfileService profileService;
    private final boolean enderChestMode;

    private int page = 0;
    private static final int PAGE_SIZE = 45;

    public InventoryPlayerSelectionGui(
            ServerOSPlugin plugin,
            InventoryService inventoryService,
            InventorySyncService syncService,
            PlayerProfileService profileService,
            boolean enderChestMode
    ) {
        super(Component.text(enderChestMode ? "Select Player (Ender Chest)" : "Select Player (Inventory)", NamedTextColor.DARK_AQUA), 6);
        this.plugin = plugin;
        this.inventoryService = inventoryService;
        this.syncService = syncService;
        this.profileService = profileService;
        this.enderChestMode = enderChestMode;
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
        fillBorder(GuiButton.of(new ItemStack(Material.GRAY_STAINED_GLASS_PANE)));

        List<TargetEntry> targets = new ArrayList<>();

        if (plugin.getServer() != null) {
            // Add online players first
            for (Player online : plugin.getServer().getOnlinePlayers()) {
                targets.add(new TargetEntry(online.getUniqueId(), online.getName(), true));
            }

            // Add known offline profiles if profileService is present
            if (profileService != null) {
                for (PlayerProfile profile : profileService.getCachedProfiles()) {
                    if (plugin.getServer().getPlayer(profile.uuid()) == null) {
                        targets.add(new TargetEntry(profile.uuid(), profile.username(), false));
                    }
                }
            }
        }

        int totalPages = Math.max(1, (int) Math.ceil((double) targets.size() / PAGE_SIZE));
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, targets.size());

        for (int i = start; i < end; i++) {
            TargetEntry entry = targets.get(i);
            int slot = i - start;

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            head.editMeta(SkullMeta.class, meta -> {
                if (plugin.getServer() != null) {
                    meta.setOwningPlayer(plugin.getServer().getOfflinePlayer(entry.uuid));
                }
                meta.displayName(Component.text(entry.name, entry.online ? NamedTextColor.GREEN : NamedTextColor.GRAY));

                List<Component> lore = new ArrayList<>();
                lore.add(Component.text(entry.online ? "● Currently Online" : "○ Currently Offline",
                        entry.online ? NamedTextColor.GREEN : NamedTextColor.DARK_GRAY));
                lore.add(Component.text("UUID: " + entry.uuid, NamedTextColor.DARK_GRAY));
                lore.add(Component.empty());
                lore.add(Component.text("▶ Click to inspect " + (enderChestMode ? "ender chest" : "inventory"), NamedTextColor.YELLOW));
                meta.lore(lore);
            });

            setButton(slot, GuiButton.of(head, ctx -> {
                if (enderChestMode) {
                    new EnderChestViewerGui(plugin, inventoryService, syncService, entry.uuid, entry.name).open(viewer);
                } else {
                    new InventoryViewerGui(plugin, inventoryService, syncService, profileService, entry.uuid, entry.name).open(viewer);
                }
            }));
        }

        // Pagination buttons
        if (page > 0) {
            ItemStack prev = new ItemStack(Material.ARROW);
            prev.editMeta(meta -> meta.displayName(Component.text("« Previous Page (" + page + "/" + totalPages + ")", NamedTextColor.YELLOW)));
            setButton(45, GuiButton.of(prev, ctx -> {
                page--;
                refresh(viewer);
            }));
        }

        if (page < totalPages - 1) {
            ItemStack next = new ItemStack(Material.ARROW);
            next.editMeta(meta -> meta.displayName(Component.text("Next Page (" + (page + 2) + "/" + totalPages + ") »", NamedTextColor.YELLOW)));
            setButton(53, GuiButton.of(next, ctx -> {
                page++;
                refresh(viewer);
            }));
        }

        // Close button
        ItemStack close = new ItemStack(Material.BARRIER);
        close.editMeta(meta -> meta.displayName(Component.text("Close", NamedTextColor.RED)));
        setButton(49, GuiButton.of(close, ctx -> ctx.player().closeInventory()));
    }

    private record TargetEntry(UUID uuid, String name, boolean online) {}
}
