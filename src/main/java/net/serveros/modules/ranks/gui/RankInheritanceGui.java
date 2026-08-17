package net.serveros.modules.ranks.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.RankInheritanceEngine;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * 36-slot GUI allowing administrators to toggle parent rank inheritance with real-time DAG cycle validation.
 */
public class RankInheritanceGui extends Gui {

    private final ServerOSPlugin plugin;
    private final RankService rankService;
    private final String rankId;
    private final RankInheritanceEngine inheritanceEngine = new RankInheritanceEngine();

    public RankInheritanceGui(ServerOSPlugin plugin, RankService rankService, String rankId) {
        super(Component.text("Rank Inheritance: " + rankId, NamedTextColor.GREEN), 4);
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

        rankService.getRanks().thenAccept(allRanksList -> {
            Runnable uiTask = () -> {
                Map<String, Rank> allRanksMap = new LinkedHashMap<>();
                for (Rank r : allRanksList) allRanksMap.put(r.id(), r);

                Rank currentRank = allRanksMap.get(rankId);
                if (currentRank == null) {
                    viewer.closeInventory();
                    return;
                }

                int slot = 10;
                for (Rank candidate : allRanksList) {
                    if (slot > 25) break;
                    if (slot % 9 == 0 || slot % 9 == 8) slot++;

                    String candidateId = candidate.id();
                    boolean isSelf = candidateId.equalsIgnoreCase(rankId);
                    boolean isInherited = currentRank.parents().contains(candidateId);
                    boolean wouldCycle = !isInherited && !inheritanceEngine.canInherit(allRanksMap, rankId, candidateId);

                    Material mat;
                    NamedTextColor color;
                    String statusText;

                    if (isSelf) {
                        mat = Material.BARRIER;
                        color = NamedTextColor.DARK_GRAY;
                        statusText = "Self (Cannot inherit self)";
                    } else if (isInherited) {
                        mat = Material.LIME_DYE;
                        color = NamedTextColor.GREEN;
                        statusText = "INHERITED (Parent rank)";
                    } else if (wouldCycle) {
                        mat = Material.RED_STAINED_GLASS_PANE;
                        color = NamedTextColor.RED;
                        statusText = "CIRCULAR CYCLE DETECTED";
                    } else {
                        mat = Material.GRAY_DYE;
                        color = NamedTextColor.GRAY;
                        statusText = "NOT INHERITED";
                    }

                    int currentSlot = slot;
                    ItemStack item = new ItemStack(mat);
                    item.editMeta(meta -> {
                        meta.displayName(Component.text(candidate.displayName(), color));
                        List<Component> lore = new ArrayList<>();
                        lore.add(Component.text("Status: " + statusText, color));
                        lore.add(Component.text("Weight: " + candidate.weight(), NamedTextColor.DARK_GRAY));
                        if (!isSelf && !wouldCycle) {
                            lore.add(Component.empty());
                            lore.add(Component.text("▶ Click to toggle inheritance", NamedTextColor.YELLOW));
                        }
                        meta.lore(lore);
                    });

                    setButton(currentSlot, GuiButton.of(item, ctx -> {
                        if (isSelf || wouldCycle) return;

                        Set<String> newParents = new LinkedHashSet<>(currentRank.parents());
                        if (isInherited) {
                            newParents.remove(candidateId);
                        } else {
                            newParents.add(candidateId);
                        }

                        rankService.updateRank(currentRank.withParents(newParents), viewer);
                        refresh(viewer);
                    }));

                    slot++;
                }

                // Back Button (Slot 27)
                ItemStack back = new ItemStack(Material.ARROW);
                back.editMeta(meta -> meta.displayName(Component.text("« Back to Rank Editor", NamedTextColor.YELLOW)));
                setButton(27, GuiButton.of(back, ctx -> new RankEditorGui(plugin, rankService, rankId).open(viewer)));
            };

            if (plugin.getServer() != null) {
                plugin.getServer().getScheduler().runTask(plugin, uiTask);
            } else {
                uiTask.run();
            }
        });
    }
}
