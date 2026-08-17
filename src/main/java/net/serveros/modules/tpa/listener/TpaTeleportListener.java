package net.serveros.modules.tpa.listener;

import net.serveros.modules.tpa.service.TpaService;
import net.serveros.modules.tpa.service.TpaTeleportService;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;

/**
 * Event listener monitoring player movement, damage, death, and disconnects during TPA teleport warmups.
 */
public class TpaTeleportListener implements Listener {

    private final TpaTeleportService teleportService;
    private final TpaService tpaService;

    public TpaTeleportListener(TpaTeleportService teleportService, TpaService tpaService) {
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.tpaService = Objects.requireNonNull(tpaService, "tpaService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!teleportService.hasActiveWarmup(player.getUniqueId())) {
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) return;

        // Skip check if block coordinates haven't changed
        if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) {
            return;
        }

        teleportService.handlePlayerMove(player, to);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (teleportService.hasActiveWarmup(player.getUniqueId())) {
                teleportService.handlePlayerDamage(player);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        teleportService.cancelWarmup(player.getUniqueId(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        teleportService.cancelWarmup(player.getUniqueId(), false);
    }
}
