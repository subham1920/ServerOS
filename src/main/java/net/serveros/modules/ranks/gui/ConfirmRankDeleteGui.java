package net.serveros.modules.ranks.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * 27-slot modal confirmation GUI for safe rank deletion and member migration.
 */
public class ConfirmRankDeleteGui extends Gui {

    private final ServerOSPlugin plugin;
    private final RankService rankService;
    private final String rankId;
    private String migrationRankId = "default";

    public ConfirmRankDeleteGui(ServerOSPlugin plugin, RankService rankService, String rankId) {
        super(Component.text("Confirm Delete: " + rankId, NamedTextColor.RED), 3);
        this.plugin = plugin;
        this.rankService = rankService;
        this.rankId = rankId;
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

        // Warning Info (Slot 4)
        ItemStack warning = new ItemStack(Material.TNT);
        warning.editMeta(meta -> {
            meta.displayName(Component.text("Permanently Delete Rank '" + rankId + "'?", NamedTextColor.RED));
            meta.lore(List.of(
                    Component.text("All members assigned to this rank will be", NamedTextColor.GRAY),
                    Component.text("migrated to: " + migrationRankId, NamedTextColor.YELLOW),
                    Component.empty(),
                    Component.text("This action cannot be undone.", NamedTextColor.DARK_RED)
            ));
        });
        setButton(4, GuiButton.of(warning));

        // Confirm Button (Slot 11)
        ItemStack confirm = new ItemStack(Material.RED_TERRACOTTA);
        confirm.editMeta(meta -> {
            meta.displayName(Component.text("✔ Confirm Permanent Deletion", NamedTextColor.RED));
            meta.lore(List.of(Component.text("▶ Click to delete rank and migrate members", NamedTextColor.GRAY)));
        });
        setButton(11, GuiButton.of(confirm, ctx -> {
            rankService.deleteRank(rankId, migrationRankId, viewer).thenAccept(success -> {
                if (success) {
                    plugin.getMessageService().send(viewer, "ranks.deleted.success",
                            net.serveros.core.message.PlaceholderRegistry.of("rank", rankId));
                    new RanksGui(plugin, rankService).open(viewer);
                } else {
                    plugin.getMessageService().send(viewer, "ranks.deleted.failed");
                    viewer.closeInventory();
                }
            });
        }));

        // Cancel Button (Slot 15)
        ItemStack cancel = new ItemStack(Material.LIME_TERRACOTTA);
        cancel.editMeta(meta -> meta.displayName(Component.text("✖ Cancel (Keep Rank)", NamedTextColor.GREEN)));
        setButton(15, GuiButton.of(cancel, ctx -> new RankEditorGui(plugin, rankService, rankId).open(viewer)));
    }
}
