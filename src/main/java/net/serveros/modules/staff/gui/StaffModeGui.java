package net.serveros.modules.staff.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.inventory.gui.InventoryPlayerSelectionGui;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.players.gui.PlayerListGui;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.staff.service.SpectateService;
import net.serveros.modules.staff.service.StaffChatService;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.StaffNotificationService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 54-slot comprehensive staff administration control center.
 */
public class StaffModeGui extends Gui {

    private final ServerOSPlugin plugin;
    private final StaffModeService staffModeService;
    private final VanishService vanishService;
    private final SpectateService spectateService;
    private final StaffChatService staffChatService;
    private final StaffNotificationService notificationService;
    private final PlayerListGui playerListGui;
    private final InventoryService inventoryService;
    private final InventorySyncService inventorySyncService;
    private final PlayerProfileService profileService;

    public StaffModeGui(
            ServerOSPlugin plugin,
            StaffModeService staffModeService,
            VanishService vanishService,
            SpectateService spectateService,
            StaffChatService staffChatService,
            StaffNotificationService notificationService,
            PlayerListGui playerListGui,
            InventoryService inventoryService,
            InventorySyncService inventorySyncService,
            PlayerProfileService profileService
    ) {
        super(Component.text("Staff Mode Command Center", NamedTextColor.DARK_AQUA), 6);
        this.plugin = plugin;
        this.staffModeService = staffModeService;
        this.vanishService = vanishService;
        this.spectateService = spectateService;
        this.staffChatService = staffChatService;
        this.notificationService = notificationService;
        this.playerListGui = playerListGui;
        this.inventoryService = inventoryService;
        this.inventorySyncService = inventorySyncService;
        this.profileService = profileService;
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
        UUID uuid = viewer.getUniqueId();

        boolean inStaffMode = staffModeService.isInStaffMode(uuid);
        boolean isVanished = vanishService.isVanished(uuid);
        boolean isChatToggled = staffChatService.isToggled(uuid);
        boolean isSpectating = spectateService.isSpectating(uuid);

        // 1. Staff Mode Toggle (Slot 11)
        ItemStack staffModeItem = new ItemStack(inStaffMode ? Material.LIME_DYE : Material.GRAY_DYE);
        staffModeItem.editMeta(meta -> {
            meta.displayName(Component.text("Staff Mode: " + (inStaffMode ? "ACTIVE" : "INACTIVE"),
                    inStaffMode ? NamedTextColor.GREEN : NamedTextColor.RED));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Equips staff hotbar tools, enables flight", NamedTextColor.GRAY));
            lore.add(Component.text("and protects your survival inventory.", NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("▶ Click to " + (inStaffMode ? "Exit" : "Enter") + " Staff Mode", NamedTextColor.YELLOW));
            meta.lore(lore);
        });
        setButton(11, GuiButton.of(staffModeItem, ctx -> {
            if (inStaffMode) {
                staffModeService.exitStaffMode(viewer);
            } else {
                staffModeService.enterStaffMode(viewer);
            }
            refresh(viewer);
        }));

        // 2. Vanish Toggle (Slot 13)
        ItemStack vanishItem = new ItemStack(isVanished ? Material.ENDER_PEARL : Material.ENDER_EYE);
        vanishItem.editMeta(meta -> {
            meta.displayName(Component.text("Vanish: " + (isVanished ? "VANISHED" : "VISIBLE"),
                    isVanished ? NamedTextColor.AQUA : NamedTextColor.GRAY));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Hides you from ordinary players while", NamedTextColor.GRAY));
            lore.add(Component.text("retaining visibility for authorized staff.", NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("▶ Click to toggle Vanish", NamedTextColor.YELLOW));
            meta.lore(lore);
        });
        setButton(13, GuiButton.of(vanishItem, ctx -> {
            vanishService.setVanished(viewer, !isVanished);
            refresh(viewer);
        }));

        // 3. Staff Chat Toggle (Slot 15)
        ItemStack chatItem = new ItemStack(isChatToggled ? Material.WRITABLE_BOOK : Material.BOOK);
        chatItem.editMeta(meta -> {
            meta.displayName(Component.text("Staff Chat: " + (isChatToggled ? "ACTIVE" : "MUTED"),
                    isChatToggled ? NamedTextColor.GOLD : NamedTextColor.GRAY));
            List<Component> lore = new ArrayList<>();
            lore.add(Component.text("Routes all regular chat directly into", NamedTextColor.GRAY));
            lore.add(Component.text("the private administrative channel.", NamedTextColor.GRAY));
            lore.add(Component.empty());
            lore.add(Component.text("▶ Click to toggle Staff Chat", NamedTextColor.YELLOW));
            meta.lore(lore);
        });
        setButton(15, GuiButton.of(chatItem, ctx -> {
            boolean toggled = staffChatService.toggle(uuid);
            plugin.getMessageService().send(viewer, toggled ? "staff.chat.toggled-on" : "staff.chat.toggled-off");
            refresh(viewer);
        }));

        // 4. Player Browser (Slot 29)
        ItemStack playerBrowser = new ItemStack(Material.COMPASS);
        playerBrowser.editMeta(meta -> {
            meta.displayName(Component.text("Player Browser", NamedTextColor.AQUA));
            meta.lore(List.of(
                    Component.text("Browse all online players with stats,", NamedTextColor.GRAY),
                    Component.text("profiles, and quick moderation actions.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to open Player Browser", NamedTextColor.YELLOW)
            ));
        });
        setButton(29, GuiButton.of(playerBrowser, ctx -> {
            if (playerListGui != null) {
                // Open PlayerListGui directly if available
                new InventoryPlayerSelectionGui(plugin, inventoryService, inventorySyncService, profileService, false).open(viewer);
            } else {
                new InventoryPlayerSelectionGui(plugin, inventoryService, inventorySyncService, profileService, false).open(viewer);
            }
        }));

        // 5. Inventory Inspection (Slot 31)
        ItemStack inspectItem = new ItemStack(Material.CHEST);
        inspectItem.editMeta(meta -> {
            meta.displayName(Component.text("Inspect Player Inventories", NamedTextColor.LIGHT_PURPLE));
            meta.lore(List.of(
                    Component.text("Open the 54-slot inventory inspector", NamedTextColor.GRAY),
                    Component.text("for online and offline players.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to select player inventory", NamedTextColor.YELLOW)
            ));
        });
        setButton(31, GuiButton.of(inspectItem, ctx -> {
            new InventoryPlayerSelectionGui(plugin, inventoryService, inventorySyncService, profileService, false).open(viewer);
        }));

        // 6. Teleport Hub (Slot 33)
        ItemStack tpItem = new ItemStack(Material.FEATHER);
        tpItem.editMeta(meta -> {
            meta.displayName(Component.text("Staff Teleportation Hub", NamedTextColor.YELLOW));
            meta.lore(List.of(
                    Component.text("Teleport to players, random users,", NamedTextColor.GRAY),
                    Component.text("or summon players to your position.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to open Teleport Hub", NamedTextColor.YELLOW)
            ));
        });
        setButton(33, GuiButton.of(tpItem, ctx -> new StaffTeleportGui(plugin, staffModeService, profileService).open(viewer)));

        // 7. Staff Settings (Slot 40)
        ItemStack settingsItem = new ItemStack(Material.COMPARATOR);
        settingsItem.editMeta(meta -> {
            meta.displayName(Component.text("Staff Preferences & Alerts", NamedTextColor.GOLD));
            meta.lore(List.of(
                    Component.text("Configure notifications, auto-vanish,", NamedTextColor.GRAY),
                    Component.text("silent chests, and personal staff options.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to open Staff Settings", NamedTextColor.YELLOW)
            ));
        });
        setButton(40, GuiButton.of(settingsItem, ctx -> new StaffSettingsGui(plugin, notificationService).open(viewer)));

        // 8. Close Button (Slot 49)
        ItemStack close = new ItemStack(Material.BARRIER);
        close.editMeta(meta -> meta.displayName(Component.text("Close Menu", NamedTextColor.RED)));
        setButton(49, GuiButton.of(close, ctx -> ctx.player().closeInventory()));
    }
}
