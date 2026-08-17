package net.serveros.modules.staff.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.staff.model.StaffPreferences;
import net.serveros.modules.staff.service.StaffNotificationService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.UUID;

/**
 * 36-slot GUI allowing staff to configure their individual alerts and operational toggles.
 */
public class StaffSettingsGui extends Gui {

    private final ServerOSPlugin plugin;
    private final StaffNotificationService notificationService;

    public StaffSettingsGui(ServerOSPlugin plugin, StaffNotificationService notificationService) {
        super(Component.text("Staff Settings & Preferences", NamedTextColor.GOLD), 4);
        this.plugin = plugin;
        this.notificationService = notificationService;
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
        StaffPreferences prefs = notificationService.getPreferences(uuid);

        // 1. Auto-Vanish on Entry (Slot 10)
        setButton(10, createToggleItem("Auto-Vanish on Entry", prefs.autoVanishOnEntry(),
                "Automatically enables vanish when entering Staff Mode.", () -> {
                    StaffPreferences updated = new StaffPreferences(
                            uuid,
                            !prefs.autoVanishOnEntry(),
                            prefs.joinNotifications(),
                            prefs.quitNotifications(),
                            prefs.punishmentNotifications(),
                            prefs.freezeNotifications(),
                            prefs.vanishNotifications(),
                            prefs.silentChests(),
                            prefs.teleportBypassWarmup()
                    );
                    notificationService.savePreferences(updated);
                    refresh(viewer);
                }));

        // 2. Join Alerts (Slot 12)
        setButton(12, createToggleItem("Player Join Alerts", prefs.joinNotifications(),
                "Receive staff notifications when players join.", () -> {
                    StaffPreferences updated = new StaffPreferences(
                            uuid,
                            prefs.autoVanishOnEntry(),
                            !prefs.joinNotifications(),
                            prefs.quitNotifications(),
                            prefs.punishmentNotifications(),
                            prefs.freezeNotifications(),
                            prefs.vanishNotifications(),
                            prefs.silentChests(),
                            prefs.teleportBypassWarmup()
                    );
                    notificationService.savePreferences(updated);
                    refresh(viewer);
                }));

        // 3. Quit Alerts (Slot 14)
        setButton(14, createToggleItem("Player Quit Alerts", prefs.quitNotifications(),
                "Receive staff notifications when players disconnect.", () -> {
                    StaffPreferences updated = new StaffPreferences(
                            uuid,
                            prefs.autoVanishOnEntry(),
                            prefs.joinNotifications(),
                            !prefs.quitNotifications(),
                            prefs.punishmentNotifications(),
                            prefs.freezeNotifications(),
                            prefs.vanishNotifications(),
                            prefs.silentChests(),
                            prefs.teleportBypassWarmup()
                    );
                    notificationService.savePreferences(updated);
                    refresh(viewer);
                }));

        // 4. Punishment Alerts (Slot 16)
        setButton(16, createToggleItem("Moderation & Ban Alerts", prefs.punishmentNotifications(),
                "Receive alerts when staff issue bans, mutes, or warnings.", () -> {
                    StaffPreferences updated = new StaffPreferences(
                            uuid,
                            prefs.autoVanishOnEntry(),
                            prefs.joinNotifications(),
                            prefs.quitNotifications(),
                            !prefs.punishmentNotifications(),
                            prefs.freezeNotifications(),
                            prefs.vanishNotifications(),
                            prefs.silentChests(),
                            prefs.teleportBypassWarmup()
                    );
                    notificationService.savePreferences(updated);
                    refresh(viewer);
                }));

        // 5. Freeze Alerts (Slot 20)
        setButton(20, createToggleItem("Freeze & Unfreeze Alerts", prefs.freezeNotifications(),
                "Receive alerts when players are frozen or unfrozen.", () -> {
                    StaffPreferences updated = new StaffPreferences(
                            uuid,
                            prefs.autoVanishOnEntry(),
                            prefs.joinNotifications(),
                            prefs.quitNotifications(),
                            prefs.punishmentNotifications(),
                            !prefs.freezeNotifications(),
                            prefs.vanishNotifications(),
                            prefs.silentChests(),
                            prefs.teleportBypassWarmup()
                    );
                    notificationService.savePreferences(updated);
                    refresh(viewer);
                }));

        // 6. Vanish Alerts (Slot 22)
        setButton(22, createToggleItem("Staff Vanish Alerts", prefs.vanishNotifications(),
                "Receive alerts when other staff vanish or unvanish.", () -> {
                    StaffPreferences updated = new StaffPreferences(
                            uuid,
                            prefs.autoVanishOnEntry(),
                            prefs.joinNotifications(),
                            prefs.quitNotifications(),
                            prefs.punishmentNotifications(),
                            prefs.freezeNotifications(),
                            !prefs.vanishNotifications(),
                            prefs.silentChests(),
                            prefs.teleportBypassWarmup()
                    );
                    notificationService.savePreferences(updated);
                    refresh(viewer);
                }));

        // 7. Silent Chests (Slot 24)
        setButton(24, createToggleItem("Silent Container Opening", prefs.silentChests(),
                "Suppresses chest opening animations and audio while vanished.", () -> {
                    StaffPreferences updated = new StaffPreferences(
                            uuid,
                            prefs.autoVanishOnEntry(),
                            prefs.joinNotifications(),
                            prefs.quitNotifications(),
                            prefs.punishmentNotifications(),
                            prefs.freezeNotifications(),
                            prefs.vanishNotifications(),
                            !prefs.silentChests(),
                            prefs.teleportBypassWarmup()
                    );
                    notificationService.savePreferences(updated);
                    refresh(viewer);
                }));

        // Back Button (Slot 27)
        ItemStack back = new ItemStack(Material.ARROW);
        back.editMeta(meta -> meta.displayName(Component.text("« Back to Command Center", NamedTextColor.YELLOW)));
        setButton(27, GuiButton.of(back, ctx -> new StaffModeGui(plugin, null, null, null, null, notificationService, null, null, null, null).open(viewer)));

        // Close Button (Slot 35)
        ItemStack close = new ItemStack(Material.BARRIER);
        close.editMeta(meta -> meta.displayName(Component.text("Close Menu", NamedTextColor.RED)));
        setButton(35, GuiButton.of(close, ctx -> ctx.player().closeInventory()));
    }

    private GuiButton createToggleItem(String name, boolean enabled, String description, Runnable onToggle) {
        ItemStack item = new ItemStack(enabled ? Material.LIME_DYE : Material.GRAY_DYE);
        item.editMeta(meta -> {
            meta.displayName(Component.text(name + ": " + (enabled ? "ENABLED" : "DISABLED"),
                    enabled ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text(description, NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle", NamedTextColor.YELLOW)
            ));
        });
        return GuiButton.of(item, ctx -> onToggle.run());
    }
}
