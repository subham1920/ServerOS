package net.serveros.modules.ranks.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 36-slot GUI allowing administrators to inspect and assign permanent or temporary ranks to players.
 */
public class PlayerRankGui extends Gui {

    private final ServerOSPlugin plugin;
    private final RankService rankService;
    private final UUID targetUuid;
    private final String targetName;

    private long selectedDurationMillis = 0L; // 0 = permanent

    public PlayerRankGui(ServerOSPlugin plugin, RankService rankService, UUID targetUuid, String targetName) {
        super(Component.text("Rank Assignment: " + targetName, NamedTextColor.GOLD), 4);
        this.plugin = plugin;
        this.rankService = rankService;
        this.targetUuid = targetUuid;
        this.targetName = targetName;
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

        rankService.getPlayerEffectiveRank(targetUuid).thenAccept(effective -> {
            rankService.getRanks().thenAccept(allRanks -> {
                Runnable uiTask = () -> {
                    // Player Profile Head (Slot 4)
                    ItemStack head = new ItemStack(Material.PLAYER_HEAD);
                    head.editMeta(SkullMeta.class, meta -> {
                        meta.displayName(Component.text(targetName, NamedTextColor.GREEN));
                        List<Component> lore = new ArrayList<>();
                        lore.add(Component.text("Current Rank: " + effective.displayName(), NamedTextColor.GOLD));
                        lore.add(Component.text("Weight / Authority: " + effective.weight(), NamedTextColor.YELLOW));
                        lore.add(Component.text("Type: " + (effective.isPermanent() ? "Permanent" : "Temporary (" + (effective.getRemainingMillis() / 1000 / 60) + "m remaining)"), NamedTextColor.GRAY));
                        meta.lore(lore);
                    });
                    setButton(4, GuiButton.of(head));

                    // Duration Presets (Slots 9, 10, 11, 12, 13, 14)
                    setButton(9, createDurationButton("Permanent", 0L, Material.NETHER_STAR, viewer));
                    setButton(10, createDurationButton("30 Minutes", 30 * 60 * 1000L, Material.CLOCK, viewer));
                    setButton(11, createDurationButton("1 Hour", 60 * 60 * 1000L, Material.CLOCK, viewer));
                    setButton(12, createDurationButton("1 Day", 24 * 60 * 60 * 1000L, Material.CLOCK, viewer));
                    setButton(13, createDurationButton("7 Days", 7 * 24 * 60 * 60 * 1000L, Material.CLOCK, viewer));
                    setButton(14, createDurationButton("30 Days", 30L * 24 * 60 * 60 * 1000L, Material.CLOCK, viewer));

                    // Available Ranks for Assignment (Slots 18..26)
                    int slot = 18;
                    for (Rank rank : allRanks) {
                        if (slot > 26) break;
                        boolean isCurrent = rank.id().equalsIgnoreCase(effective.primaryGroupId());

                        ItemStack item = new ItemStack(isCurrent ? Material.EMERALD : Material.GOLD_INGOT);
                        item.editMeta(meta -> {
                            meta.displayName(Component.text(rank.displayName(), isCurrent ? NamedTextColor.GREEN : NamedTextColor.GOLD));
                            List<Component> lore = new ArrayList<>();
                            lore.add(Component.text("Weight: " + rank.weight(), NamedTextColor.GRAY));
                            if (isCurrent) {
                                lore.add(Component.text("✔ Current Active Rank", NamedTextColor.GREEN));
                            } else {
                                lore.add(Component.empty());
                                lore.add(Component.text("▶ Click to assign (" + (selectedDurationMillis == 0 ? "Permanent" : (selectedDurationMillis / 60000) + "m") + ")", NamedTextColor.YELLOW));
                            }
                            meta.lore(lore);
                        });

                        setButton(slot, GuiButton.of(item, ctx -> {
                            rankService.setPlayerRank(targetUuid, rank.id(), selectedDurationMillis, viewer).thenAccept(success -> {
                                if (success) {
                                    plugin.getMessageService().send(viewer, "ranks.assigned.success",
                                            net.serveros.core.message.PlaceholderRegistry.of("player", targetName),
                                            net.serveros.core.message.PlaceholderRegistry.of("rank", rank.displayName()));
                                    refresh(viewer);
                                }
                            });
                        }));
                        slot++;
                    }

                    // Close Button (Slot 31)
                    ItemStack close = new ItemStack(Material.BARRIER);
                    close.editMeta(meta -> meta.displayName(Component.text("Close Menu", NamedTextColor.RED)));
                    setButton(31, GuiButton.of(close, ctx -> ctx.player().closeInventory()));
                };

                if (plugin.getServer() != null) {
                    plugin.getServer().getScheduler().runTask(plugin, uiTask);
                } else {
                    uiTask.run();
                }
            });
        });
    }

    private GuiButton createDurationButton(String label, long durationMillis, Material mat, Player viewer) {
        boolean selected = selectedDurationMillis == durationMillis;
        ItemStack item = new ItemStack(selected ? Material.LIME_DYE : mat);
        item.editMeta(meta -> {
            meta.displayName(Component.text(label + (selected ? " [SELECTED]" : ""),
                    selected ? NamedTextColor.GREEN : NamedTextColor.WHITE));
            meta.lore(List.of(
                    Component.text("Duration: " + label, NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to select duration", NamedTextColor.YELLOW)
            ));
        });
        return GuiButton.of(item, ctx -> {
            selectedDurationMillis = durationMillis;
            refresh(viewer);
        });
    }
}
