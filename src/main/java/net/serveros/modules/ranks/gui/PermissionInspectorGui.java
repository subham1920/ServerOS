package net.serveros.modules.ranks.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.ranks.model.EffectivePermission;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * 54-slot paginated GUI displaying effective permission tree nodes and resolution origins for a player.
 */
public class PermissionInspectorGui extends Gui {

    private final ServerOSPlugin plugin;
    private final RankService rankService;
    private final UUID targetUuid;
    private final String targetName;
    private int page = 0;
    private static final int PAGE_SIZE = 45;

    public PermissionInspectorGui(ServerOSPlugin plugin, RankService rankService, UUID targetUuid, String targetName) {
        super(Component.text("Permission Inspector: " + targetName, NamedTextColor.DARK_AQUA), 6);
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

        rankService.getEffectivePermissions(targetUuid).thenAccept(permList -> {
            Runnable uiTask = () -> {
                int totalPages = Math.max(1, (int) Math.ceil((double) permList.size() / PAGE_SIZE));
                if (page >= totalPages) page = totalPages - 1;
                if (page < 0) page = 0;

                int start = page * PAGE_SIZE;
                int end = Math.min(start + PAGE_SIZE, permList.size());

                for (int i = start; i < end; i++) {
                    EffectivePermission perm = permList.get(i);
                    int slot = i - start;

                    boolean allowed = perm.value();
                    ItemStack item = new ItemStack(allowed ? Material.LIME_DYE : Material.RED_DYE);
                    item.editMeta(meta -> {
                        meta.displayName(Component.text(perm.node(), allowed ? NamedTextColor.GREEN : NamedTextColor.RED));
                        List<Component> lore = new ArrayList<>();
                        lore.add(Component.text("State: " + (allowed ? "ALLOWED" : "DENIED"), allowed ? NamedTextColor.GREEN : NamedTextColor.RED));
                        lore.add(Component.text("Origin: " + perm.origin().getDisplayName(), NamedTextColor.YELLOW));
                        lore.add(Component.text("Source: " + perm.sourceName(), NamedTextColor.GRAY));
                        meta.lore(lore);
                    });

                    setButton(slot, GuiButton.of(item));
                }

                // Info / Target Name (Slot 49)
                ItemStack info = new ItemStack(Material.PAPER);
                info.editMeta(meta -> {
                    meta.displayName(Component.text("Target: " + targetName, NamedTextColor.GOLD));
                    meta.lore(List.of(
                            Component.text("Total Effective Nodes: " + permList.size(), NamedTextColor.GRAY)
                    ));
                });
                setButton(49, GuiButton.of(info));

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
