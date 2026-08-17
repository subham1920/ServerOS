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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 54-slot paginated GUI for managing direct permission nodes on a rank.
 */
public class RankPermissionsGui extends Gui {

    private final ServerOSPlugin plugin;
    private final RankService rankService;
    private final String rankId;
    private int page = 0;
    private static final int PAGE_SIZE = 45;

    public RankPermissionsGui(ServerOSPlugin plugin, RankService rankService, String rankId) {
        super(Component.text("Rank Permissions: " + rankId, NamedTextColor.LIGHT_PURPLE), 6);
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
                List<Map.Entry<String, Boolean>> permList = new ArrayList<>(rank.permissions().entrySet());

                int totalPages = Math.max(1, (int) Math.ceil((double) permList.size() / PAGE_SIZE));
                if (page >= totalPages) page = totalPages - 1;
                if (page < 0) page = 0;

                int start = page * PAGE_SIZE;
                int end = Math.min(start + PAGE_SIZE, permList.size());

                for (int i = start; i < end; i++) {
                    Map.Entry<String, Boolean> entry = permList.get(i);
                    int slot = i - start;

                    String node = entry.getKey();
                    boolean allowed = entry.getValue();

                    ItemStack item = new ItemStack(allowed ? Material.LIME_DYE : Material.RED_DYE);
                    item.editMeta(meta -> {
                        meta.displayName(Component.text(node, allowed ? NamedTextColor.GREEN : NamedTextColor.RED));
                        List<Component> lore = new ArrayList<>();
                        lore.add(Component.text("Status: " + (allowed ? "GRANTED (Allow)" : "DENIED (Deny)"),
                                allowed ? NamedTextColor.GREEN : NamedTextColor.RED));
                        lore.add(Component.empty());
                        lore.add(Component.text("▶ Left-Click: Toggle Allow / Deny", NamedTextColor.YELLOW));
                        lore.add(Component.text("▶ Right-Click: Remove Permission", NamedTextColor.RED));
                        meta.lore(lore);
                    });

                    setButton(slot, GuiButton.of(item, ctx -> {
                        Map<String, Boolean> updated = new LinkedHashMap<>(rank.permissions());
                        if (ctx.event().isRightClick()) {
                            updated.remove(node);
                        } else {
                            updated.put(node, !allowed);
                        }
                        rankService.updateRank(rank.withPermissions(updated), viewer);
                        refresh(viewer);
                    }));
                }

                // Add Permission Info (Slot 49)
                ItemStack addInfo = new ItemStack(Material.PAPER);
                addInfo.editMeta(meta -> {
                    meta.displayName(Component.text("Add Permission Node", NamedTextColor.YELLOW));
                    meta.lore(List.of(
                            Component.text("Use command to add permission nodes:", NamedTextColor.GRAY),
                            Component.text("/permission rank " + rankId + " <node> allow|deny", NamedTextColor.AQUA)
                    ));
                });
                setButton(49, GuiButton.of(addInfo));

                // Back Button (Slot 45)
                ItemStack back = new ItemStack(Material.ARROW);
                back.editMeta(meta -> meta.displayName(Component.text("« Back to Rank Editor", NamedTextColor.YELLOW)));
                setButton(45, GuiButton.of(back, ctx -> new RankEditorGui(plugin, rankService, rankId).open(viewer)));

                // Pagination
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
