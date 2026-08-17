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

import java.util.ArrayList;
import java.util.List;

/**
 * 54-slot paginated GUI listing all loaded server ranks and provider metadata.
 */
public class RanksGui extends Gui {

    private final ServerOSPlugin plugin;
    private final RankService rankService;
    private int page = 0;
    private static final int PAGE_SIZE = 45;

    public RanksGui(ServerOSPlugin plugin, RankService rankService) {
        super(Component.text("Server Ranks & Groups", NamedTextColor.GOLD), 6);
        this.plugin = plugin;
        this.rankService = rankService;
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

        rankService.getRanks().thenAccept(ranks -> {
            Runnable uiTask = () -> {
                int totalPages = Math.max(1, (int) Math.ceil((double) ranks.size() / PAGE_SIZE));
                if (page >= totalPages) page = totalPages - 1;
                if (page < 0) page = 0;

                int start = page * PAGE_SIZE;
                int end = Math.min(start + PAGE_SIZE, ranks.size());

                for (int i = start; i < end; i++) {
                    Rank rank = ranks.get(i);
                    int slot = i - start;

                    ItemStack item = new ItemStack(rank.isDefault() ? Material.NETHER_STAR : Material.GOLD_INGOT);
                    item.editMeta(meta -> {
                        meta.displayName(Component.text(rank.displayName(), NamedTextColor.GOLD));
                        List<Component> lore = new ArrayList<>();
                        lore.add(Component.text("ID: " + rank.id(), NamedTextColor.DARK_GRAY));
                        lore.add(Component.text("Weight / Priority: " + rank.weight(), NamedTextColor.YELLOW));
                        lore.add(Component.text("Prefix: " + (rank.prefix().isBlank() ? "none" : rank.prefix()), NamedTextColor.GRAY));
                        lore.add(Component.text("Suffix: " + (rank.suffix().isBlank() ? "none" : rank.suffix()), NamedTextColor.GRAY));
                        lore.add(Component.text("Permissions: " + rank.permissions().size(), NamedTextColor.GRAY));
                        lore.add(Component.text("Inherits: " + rank.parents().size() + " parent ranks", NamedTextColor.GRAY));
                        if (rank.isDefault()) {
                            lore.add(Component.text("★ Default Member Rank", NamedTextColor.AQUA));
                        }
                        lore.add(Component.empty());
                        lore.add(Component.text("▶ Click to edit rank settings", NamedTextColor.YELLOW));
                        meta.lore(lore);
                    });

                    setButton(slot, GuiButton.of(item, ctx -> new RankEditorGui(plugin, rankService, rank.id()).open(viewer)));
                }

                // Provider Badge & Create Button (Slot 49)
                ItemStack createItem = new ItemStack(Material.ANVIL);
                createItem.editMeta(meta -> {
                    meta.displayName(Component.text("Provider: " + rankService.getProviderName(), NamedTextColor.AQUA));
                    meta.lore(List.of(
                            Component.text("Active backend engine: " + rankService.getProviderName(), NamedTextColor.GRAY),
                            Component.empty(),
                            Component.text("Use /ranks create <id> <weight> to add ranks", NamedTextColor.DARK_GRAY)
                    ));
                });
                setButton(49, GuiButton.of(createItem));

                // Pagination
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
            };

            if (plugin.getServer() != null) {
                plugin.getServer().getScheduler().runTask(plugin, uiTask);
            } else {
                uiTask.run();
            }
        });
    }
}
