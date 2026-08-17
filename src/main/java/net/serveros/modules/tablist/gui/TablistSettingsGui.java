package net.serveros.modules.tablist.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.tablist.model.TabSortMode;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;

/**
 * 36-slot administrative configuration GUI for inspecting and toggling Tablist runtime settings.
 */
public class TablistSettingsGui extends Gui {

    private final ServerOSPlugin plugin;
    private final TablistService tablistService;

    public TablistSettingsGui(ServerOSPlugin plugin, TablistService tablistService) {
        super(Component.text("Tablist Settings", NamedTextColor.DARK_AQUA), 4);
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.tablistService = Objects.requireNonNull(tablistService, "tablistService cannot be null");
    }

    public void refresh(Player viewer) {
        build(viewer);
    }

    @Override
    public void open(Player viewer) {
        build(viewer);
        super.open(viewer);
    }

    private void build(Player viewer) {
        TablistConfig config = tablistService.getConfig();

        // 1. Header Toggle (Slot 10)
        ItemStack headerItem = new ItemStack(config.headerEnabled() ? Material.LIME_BANNER : Material.GRAY_BANNER);
        headerItem.editMeta(meta -> {
            meta.displayName(Component.text("Header: " + (config.headerEnabled() ? "ENABLED" : "DISABLED"),
                    config.headerEnabled() ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("Lines: " + config.headerLines().size(), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle header", NamedTextColor.YELLOW)
            ));
        });
        setButton(10, GuiButton.of(headerItem, ctx -> {
            TablistConfig updated = new TablistConfig(
                    config.enabled(),
                    !config.headerEnabled(),
                    config.headerLines(),
                    config.footerEnabled(),
                    config.footerLines(),
                    config.nameFormat(),
                    config.showPing(),
                    config.pingFormat(),
                    config.sortingEnabled(),
                    config.sortMode(),
                    config.staffIndicatorEnabled(),
                    config.staffIndicatorText(),
                    config.vanishedIndicatorEnabled(),
                    config.vanishedIndicatorText(),
                    config.animationEnabled(),
                    config.animationIntervalTicks(),
                    config.headerFrames(),
                    config.footerFrames(),
                    config.updateIntervalTicks()
            );
            tablistService.setConfig(updated);
            refresh(viewer);
        }));

        // 2. Footer Toggle (Slot 12)
        ItemStack footerItem = new ItemStack(config.footerEnabled() ? Material.LIME_BANNER : Material.GRAY_BANNER);
        footerItem.editMeta(meta -> {
            meta.displayName(Component.text("Footer: " + (config.footerEnabled() ? "ENABLED" : "DISABLED"),
                    config.footerEnabled() ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("Lines: " + config.footerLines().size(), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle footer", NamedTextColor.YELLOW)
            ));
        });
        setButton(12, GuiButton.of(footerItem, ctx -> {
            TablistConfig updated = new TablistConfig(
                    config.enabled(),
                    config.headerEnabled(),
                    config.headerLines(),
                    !config.footerEnabled(),
                    config.footerLines(),
                    config.nameFormat(),
                    config.showPing(),
                    config.pingFormat(),
                    config.sortingEnabled(),
                    config.sortMode(),
                    config.staffIndicatorEnabled(),
                    config.staffIndicatorText(),
                    config.vanishedIndicatorEnabled(),
                    config.vanishedIndicatorText(),
                    config.animationEnabled(),
                    config.animationIntervalTicks(),
                    config.headerFrames(),
                    config.footerFrames(),
                    config.updateIntervalTicks()
            );
            tablistService.setConfig(updated);
            refresh(viewer);
        }));

        // 3. Sorting Mode Selector (Slot 14)
        ItemStack sortItem = new ItemStack(Material.COMPASS);
        sortItem.editMeta(meta -> {
            meta.displayName(Component.text("Sort Mode: " + config.sortMode().getDisplayName(), NamedTextColor.GOLD));
            meta.lore(List.of(
                    Component.text(config.sortMode().getDescription(), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to cycle sorting mode", NamedTextColor.YELLOW)
            ));
        });
        setButton(14, GuiButton.of(sortItem, ctx -> {
            TabSortMode nextMode = config.sortMode().next();
            TablistConfig updated = new TablistConfig(
                    config.enabled(),
                    config.headerEnabled(),
                    config.headerLines(),
                    config.footerEnabled(),
                    config.footerLines(),
                    config.nameFormat(),
                    config.showPing(),
                    config.pingFormat(),
                    config.sortingEnabled(),
                    nextMode,
                    config.staffIndicatorEnabled(),
                    config.staffIndicatorText(),
                    config.vanishedIndicatorEnabled(),
                    config.vanishedIndicatorText(),
                    config.animationEnabled(),
                    config.animationIntervalTicks(),
                    config.headerFrames(),
                    config.footerFrames(),
                    config.updateIntervalTicks()
            );
            tablistService.setConfig(updated);
            refresh(viewer);
        }));

        // 4. Ping Display Toggle (Slot 16)
        ItemStack pingItem = new ItemStack(config.showPing() ? Material.ENDER_EYE : Material.ENDER_PEARL);
        pingItem.editMeta(meta -> {
            meta.displayName(Component.text("Ping in Names: " + (config.showPing() ? "SHOWN" : "HIDDEN"),
                    config.showPing() ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("Shows connection latency directly in tablist names.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle ping display", NamedTextColor.YELLOW)
            ));
        });
        setButton(16, GuiButton.of(pingItem, ctx -> {
            TablistConfig updated = new TablistConfig(
                    config.enabled(),
                    config.headerEnabled(),
                    config.headerLines(),
                    config.footerEnabled(),
                    config.footerLines(),
                    config.nameFormat(),
                    !config.showPing(),
                    config.pingFormat(),
                    config.sortingEnabled(),
                    config.sortMode(),
                    config.staffIndicatorEnabled(),
                    config.staffIndicatorText(),
                    config.vanishedIndicatorEnabled(),
                    config.vanishedIndicatorText(),
                    config.animationEnabled(),
                    config.animationIntervalTicks(),
                    config.headerFrames(),
                    config.footerFrames(),
                    config.updateIntervalTicks()
            );
            tablistService.setConfig(updated);
            refresh(viewer);
        }));

        // 5. Staff Indicator Toggle (Slot 20)
        ItemStack staffItem = new ItemStack(config.staffIndicatorEnabled() ? Material.GOLDEN_HELMET : Material.CHAINMAIL_HELMET);
        staffItem.editMeta(meta -> {
            meta.displayName(Component.text("Staff Indicator: " + (config.staffIndicatorEnabled() ? "ENABLED" : "DISABLED"),
                    config.staffIndicatorEnabled() ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("Badge: " + config.staffIndicatorText(), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle staff indicator", NamedTextColor.YELLOW)
            ));
        });
        setButton(20, GuiButton.of(staffItem, ctx -> {
            TablistConfig updated = new TablistConfig(
                    config.enabled(),
                    config.headerEnabled(),
                    config.headerLines(),
                    config.footerEnabled(),
                    config.footerLines(),
                    config.nameFormat(),
                    config.showPing(),
                    config.pingFormat(),
                    config.sortingEnabled(),
                    config.sortMode(),
                    !config.staffIndicatorEnabled(),
                    config.staffIndicatorText(),
                    config.vanishedIndicatorEnabled(),
                    config.vanishedIndicatorText(),
                    config.animationEnabled(),
                    config.animationIntervalTicks(),
                    config.headerFrames(),
                    config.footerFrames(),
                    config.updateIntervalTicks()
            );
            tablistService.setConfig(updated);
            refresh(viewer);
        }));

        // 6. Animation Toggle (Slot 22)
        ItemStack animItem = new ItemStack(config.animationEnabled() ? Material.CLOCK : Material.RECOVERY_COMPASS);
        animItem.editMeta(meta -> {
            meta.displayName(Component.text("Animation: " + (config.animationEnabled() ? "ENABLED" : "DISABLED"),
                    config.animationEnabled() ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("Interval: " + config.animationIntervalTicks() + " ticks", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle animation", NamedTextColor.YELLOW)
            ));
        });
        setButton(22, GuiButton.of(animItem, ctx -> {
            TablistConfig updated = new TablistConfig(
                    config.enabled(),
                    config.headerEnabled(),
                    config.headerLines(),
                    config.footerEnabled(),
                    config.footerLines(),
                    config.nameFormat(),
                    config.showPing(),
                    config.pingFormat(),
                    config.sortingEnabled(),
                    config.sortMode(),
                    config.staffIndicatorEnabled(),
                    config.staffIndicatorText(),
                    config.vanishedIndicatorEnabled(),
                    config.vanishedIndicatorText(),
                    !config.animationEnabled(),
                    config.animationIntervalTicks(),
                    config.headerFrames(),
                    config.footerFrames(),
                    config.updateIntervalTicks()
            );
            tablistService.setConfig(updated);
            refresh(viewer);
        }));

        // 7. Preview Tablist (Slot 24)
        ItemStack previewItem = new ItemStack(Material.PAPER);
        previewItem.editMeta(meta -> {
            meta.displayName(Component.text("Preview Tablist", NamedTextColor.AQUA));
            meta.lore(List.of(
                    Component.text("Renders and pushes the current header and footer to your screen.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to test live preview", NamedTextColor.YELLOW)
            ));
        });
        setButton(24, GuiButton.of(previewItem, ctx -> {
            tablistService.updatePlayer(viewer);
            plugin.getMessageService().send(viewer, "tablist.preview.sent");
        }));

        // 8. Close Button (Slot 31)
        ItemStack closeItem = new ItemStack(Material.BARRIER);
        closeItem.editMeta(meta -> meta.displayName(Component.text("Close Menu", NamedTextColor.RED)));
        setButton(31, GuiButton.of(closeItem, ctx -> viewer.closeInventory()));
    }
}
