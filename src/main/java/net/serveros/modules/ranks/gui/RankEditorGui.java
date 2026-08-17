package net.serveros.modules.ranks.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * 36-slot GUI modal for editing a specific rank's attributes, permissions, and inheritance.
 */
public class RankEditorGui extends Gui {

    private final ServerOSPlugin plugin;
    private final RankService rankService;
    private final String rankId;

    public RankEditorGui(ServerOSPlugin plugin, RankService rankService, String rankId) {
        super(Component.text("Rank Editor: " + rankId, NamedTextColor.GOLD), 4);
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

        rankService.getRank(rankId).thenAccept(optRank -> {
            Runnable uiTask = () -> {
                if (optRank.isEmpty()) {
                    viewer.closeInventory();
                    return;
                }

                Rank rank = optRank.get();

                // 1. Info / Display Name (Slot 10)
                ItemStack infoItem = new ItemStack(Material.NAME_TAG);
                infoItem.editMeta(meta -> {
                    meta.displayName(Component.text("Display Name: " + rank.displayName(), NamedTextColor.GOLD));
                    meta.lore(List.of(
                            Component.text("Rank ID: " + rank.id(), NamedTextColor.GRAY),
                            Component.text("Color Tag: " + rank.color(), NamedTextColor.GRAY)
                    ));
                });
                setButton(10, GuiButton.of(infoItem));

                // 2. Prefix & Suffix (Slot 12)
                ItemStack prefixItem = new ItemStack(Material.FEATHER);
                prefixItem.editMeta(meta -> {
                    meta.displayName(Component.text("Prefix & Suffix", NamedTextColor.AQUA));
                    meta.lore(List.of(
                            Component.text("Prefix: " + (rank.prefix().isBlank() ? "none" : rank.prefix()), NamedTextColor.GRAY),
                            Component.text("Suffix: " + (rank.suffix().isBlank() ? "none" : rank.suffix()), NamedTextColor.GRAY)
                    ));
                });
                setButton(12, GuiButton.of(prefixItem));

                // 3. Weight / Priority (Slot 14)
                ItemStack weightItem = new ItemStack(Material.ANVIL);
                weightItem.editMeta(meta -> {
                    meta.displayName(Component.text("Weight / Priority: " + rank.weight(), NamedTextColor.YELLOW));
                    meta.lore(List.of(
                            Component.text("Determines staff authority and inheritance precedence.", NamedTextColor.GRAY)
                    ));
                });
                setButton(14, GuiButton.of(weightItem));

                // 4. Permissions (Slot 16)
                ItemStack permsItem = new ItemStack(Material.BOOK);
                permsItem.editMeta(meta -> {
                    meta.displayName(Component.text("Manage Permissions (" + rank.permissions().size() + ")", NamedTextColor.LIGHT_PURPLE));
                    meta.lore(List.of(
                            Component.text("View, add, grant, or deny permission nodes.", NamedTextColor.GRAY),
                            Component.empty(),
                            Component.text("▶ Click to view permissions", NamedTextColor.YELLOW)
                    ));
                });
                setButton(16, GuiButton.of(permsItem, ctx -> new RankPermissionsGui(plugin, rankService, rankId).open(viewer)));

                // 5. Inheritance (Slot 20)
                ItemStack inhItem = new ItemStack(Material.IRON_BARS);
                inhItem.editMeta(meta -> {
                    meta.displayName(Component.text("Manage Inheritance (" + rank.parents().size() + ")", NamedTextColor.GREEN));
                    meta.lore(List.of(
                            Component.text("Configure parent ranks inherited by this rank.", NamedTextColor.GRAY),
                            Component.empty(),
                            Component.text("▶ Click to manage inheritance", NamedTextColor.YELLOW)
                    ));
                });
                setButton(20, GuiButton.of(inhItem, ctx -> new RankInheritanceGui(plugin, rankService, rankId).open(viewer)));

                // 6. Set as Default Rank (Slot 22)
                ItemStack defaultItem = new ItemStack(rank.isDefault() ? Material.LIME_DYE : Material.GRAY_DYE);
                defaultItem.editMeta(meta -> {
                    meta.displayName(Component.text("Default Rank: " + (rank.isDefault() ? "YES" : "NO"),
                            rank.isDefault() ? NamedTextColor.GREEN : NamedTextColor.RED));
                    meta.lore(List.of(
                            Component.text("Automatically assigned to players without explicit ranks.", NamedTextColor.GRAY),
                            Component.empty(),
                            Component.text("▶ Click to toggle default status", NamedTextColor.YELLOW)
                    ));
                });
                setButton(22, GuiButton.of(defaultItem, ctx -> {
                    if (!rank.isDefault()) {
                        Rank updated = rank.withDefault(true);
                        rankService.updateRank(updated, viewer);
                        refresh(viewer);
                    }
                }));

                // 7. Delete Rank (Slot 24)
                ItemStack deleteItem = new ItemStack(Material.BARRIER);
                deleteItem.editMeta(meta -> {
                    meta.displayName(Component.text("Delete Rank", NamedTextColor.RED));
                    meta.lore(List.of(
                            Component.text("Permanently deletes this rank and migrates members.", NamedTextColor.GRAY),
                            Component.empty(),
                            Component.text("▶ Click to delete rank", NamedTextColor.RED)
                    ));
                });
                setButton(24, GuiButton.of(deleteItem, ctx -> new ConfirmRankDeleteGui(plugin, rankService, rankId).open(viewer)));

                // Back Button (Slot 27)
                ItemStack back = new ItemStack(Material.ARROW);
                back.editMeta(meta -> meta.displayName(Component.text("« Back to Ranks", NamedTextColor.YELLOW)));
                setButton(27, GuiButton.of(back, ctx -> new RanksGui(plugin, rankService).open(viewer)));

                // Close Button (Slot 35)
                ItemStack close = new ItemStack(Material.BARRIER);
                close.editMeta(meta -> meta.displayName(Component.text("Close Menu", NamedTextColor.RED)));
                setButton(35, GuiButton.of(close, ctx -> ctx.player().closeInventory()));
            };

            if (plugin.getServer() != null) {
                plugin.getServer().getScheduler().runTask(plugin, uiTask);
            } else {
                uiTask.run();
            }
        });
    }
}
