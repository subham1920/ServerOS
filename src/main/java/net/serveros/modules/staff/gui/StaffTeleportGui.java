package net.serveros.modules.staff.gui;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.staff.service.StaffModeService;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 54-slot paginated GUI for staff teleportation actions and random player teleport.
 */
public class StaffTeleportGui extends Gui {

    private final ServerOSPlugin plugin;
    private final StaffModeService staffModeService;
    private final PlayerProfileService profileService;

    private int page = 0;
    private static final int PAGE_SIZE = 45;

    public StaffTeleportGui(ServerOSPlugin plugin, StaffModeService staffModeService, PlayerProfileService profileService) {
        super(Component.text("Staff Teleportation Hub", NamedTextColor.DARK_AQUA), 6);
        this.plugin = plugin;
        this.staffModeService = staffModeService;
        this.profileService = profileService;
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

        List<Player> eligibleTargets = new ArrayList<>();
        if (plugin.getServer() != null) {
            for (Player p : plugin.getServer().getOnlinePlayers()) {
                if (!p.equals(viewer)) {
                    eligibleTargets.add(p);
                }
            }
        }

        int totalPages = Math.max(1, (int) Math.ceil((double) eligibleTargets.size() / PAGE_SIZE));
        if (page >= totalPages) page = totalPages - 1;
        if (page < 0) page = 0;

        int start = page * PAGE_SIZE;
        int end = Math.min(start + PAGE_SIZE, eligibleTargets.size());

        for (int i = start; i < end; i++) {
            Player target = eligibleTargets.get(i);
            int slot = i - start;

            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            head.editMeta(SkullMeta.class, meta -> {
                meta.setOwningPlayer(target);
                meta.displayName(Component.text(target.getName(), NamedTextColor.GREEN));
                List<Component> lore = new ArrayList<>();
                lore.add(Component.text("World: " + (target.getWorld() != null ? target.getWorld().getName() : "unknown"), NamedTextColor.GRAY));
                lore.add(Component.text(String.format("Health: %.1f/20.0", target.getHealth()), NamedTextColor.RED));
                lore.add(Component.text("Ping: " + target.getPing() + "ms", NamedTextColor.YELLOW));
                lore.add(Component.empty());
                lore.add(Component.text("▶ Click to teleport to player", NamedTextColor.YELLOW));
                meta.lore(lore);
            });

            setButton(slot, GuiButton.of(head, ctx -> {
                viewer.teleport(target.getLocation());
                plugin.getMessageService().send(viewer, "staff.teleport.success",
                        net.serveros.core.message.PlaceholderRegistry.of("player", target.getName()));
                ctx.player().closeInventory();
            }));
        }

        // Random Player Teleport Button (Slot 49)
        ItemStack randomTp = new ItemStack(Material.CLOCK);
        randomTp.editMeta(meta -> {
            meta.displayName(Component.text("Random Player Teleport", NamedTextColor.LIGHT_PURPLE));
            meta.lore(List.of(
                    Component.text("Teleports you to a randomly selected", NamedTextColor.GRAY),
                    Component.text("active online player on the server.", NamedTextColor.GRAY),
                    Component.empty(),
                    Component.text("▶ Click to Random Teleport", NamedTextColor.YELLOW)
            ));
        });
        setButton(49, GuiButton.of(randomTp, ctx -> {
            List<Player> randomCandidates = new ArrayList<>();
            if (plugin.getServer() != null) {
                for (Player p : plugin.getServer().getOnlinePlayers()) {
                    if (!p.equals(viewer) && !staffModeService.isInStaffMode(p.getUniqueId()) && p.getGameMode() != GameMode.SPECTATOR) {
                        randomCandidates.add(p);
                    }
                }
            }

            if (randomCandidates.isEmpty()) {
                plugin.getMessageService().send(viewer, "staff.teleport.no-eligible-players");
                return;
            }

            Player chosen = randomCandidates.get(ThreadLocalRandom.current().nextInt(randomCandidates.size()));
            viewer.teleport(chosen.getLocation());
            plugin.getMessageService().send(viewer, "staff.teleport.random-success",
                    net.serveros.core.message.PlaceholderRegistry.of("player", chosen.getName()));
            ctx.player().closeInventory();
        }));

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
    }
}
