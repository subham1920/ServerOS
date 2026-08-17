package net.serveros.modules.scoreboard.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import net.serveros.modules.scoreboard.model.ScoreboardTemplate;
import net.serveros.modules.scoreboard.service.ScoreboardService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 36-slot administrative and player configuration GUI for Scoreboard settings.
 */
public class ScoreboardSettingsGui extends Gui {

    private final ServerOSPlugin plugin;
    private final ScoreboardService scoreboardService;

    public ScoreboardSettingsGui(ServerOSPlugin plugin, ScoreboardService scoreboardService) {
        super(Component.text("Scoreboard Settings", NamedTextColor.DARK_AQUA), 4);
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.scoreboardService = Objects.requireNonNull(scoreboardService, "scoreboardService cannot be null");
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
        UUID uuid = viewer.getUniqueId();
        boolean personalEnabled = scoreboardService.getPreferenceService().isScoreboardEnabled(uuid);
        ScoreboardConfig config = scoreboardService.getConfig();
        ScoreboardTemplate currentTpl = scoreboardService.getTemplateSelectionService().selectTemplate(viewer, config);

        // 1. Personal Scoreboard Toggle (Slot 10)
        ItemStack toggleItem = new ItemStack(personalEnabled ? Material.LIME_BANNER : Material.GRAY_BANNER);
        toggleItem.editMeta(meta -> {
            meta.displayName(Component.text("Sidebar: " + (personalEnabled ? "ENABLED" : "DISABLED"),
                    personalEnabled ? NamedTextColor.GREEN : NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("Toggles your personal sidebar visibility.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to toggle", NamedTextColor.YELLOW)
            ));
        });
        setButton(10, GuiButton.of(toggleItem, ctx -> {
            scoreboardService.toggleScoreboard(viewer);
            plugin.getMessageService().send(viewer, "scoreboard.toggle.feedback",
                    net.serveros.core.message.PlaceholderRegistry.of("state", !personalEnabled ? "enabled" : "disabled"));
            refresh(viewer);
        }));

        // 2. Active Template Info (Slot 12)
        ItemStack tplItem = new ItemStack(Material.PAINTING);
        tplItem.editMeta(meta -> {
            meta.displayName(Component.text("Active Template: " + currentTpl.displayName(), NamedTextColor.GOLD));
            meta.lore(List.of(
                    Component.text("ID: " + currentTpl.id(), NamedTextColor.GRAY),
                    Component.text("Lines: " + currentTpl.lines().size(), NamedTextColor.GRAY),
                    Component.text("Priority: " + currentTpl.priority(), NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("Total Templates: " + config.templates().size(), NamedTextColor.DARK_GRAY)
            ));
        });
        setButton(12, GuiButton.of(tplItem, ctx -> {}));

        // 3. Ownership Mode Info (Slot 14)
        ItemStack ownerItem = new ItemStack(Material.SHIELD);
        ownerItem.editMeta(meta -> {
            meta.displayName(Component.text("Ownership Mode: " + config.ownershipMode().getDisplayName(), NamedTextColor.AQUA));
            meta.lore(List.of(
                    Component.text("Takeover Policy: " + config.takeoverPolicy().getDisplayName(), NamedTextColor.GRAY),
                    Component.text("Restore Previous: " + config.restorePrevious(), NamedTextColor.GRAY)
            ));
        });
        setButton(14, GuiButton.of(ownerItem, ctx -> {}));

        // 4. Force Refresh / Live Preview (Slot 16)
        ItemStack previewItem = new ItemStack(Material.COMPASS);
        previewItem.editMeta(meta -> {
            meta.displayName(Component.text("Force Refresh Scoreboard", NamedTextColor.YELLOW));
            meta.lore(List.of(
                    Component.text("Re-evaluates template and refreshes all dynamic lines.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to refresh", NamedTextColor.YELLOW)
            ));
        });
        setButton(16, GuiButton.of(previewItem, ctx -> {
            scoreboardService.updatePlayer(viewer, true);
            plugin.getMessageService().send(viewer, "scoreboard.preview.sent");
        }));

        // 5. Close Menu (Slot 31)
        ItemStack closeItem = new ItemStack(Material.BARRIER);
        closeItem.editMeta(meta -> meta.displayName(Component.text("Close Menu", NamedTextColor.RED)));
        setButton(31, GuiButton.of(closeItem, ctx -> viewer.closeInventory()));
    }
}
