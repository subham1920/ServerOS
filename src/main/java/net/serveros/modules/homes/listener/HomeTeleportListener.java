package net.serveros.modules.homes.listener;

import net.serveros.modules.homes.service.HomeService;
import net.serveros.modules.homes.service.HomeTeleportService;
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
 * Event listener monitoring player movement, damage, death, and disconnects during home teleport warmups.
 */
public class HomeTeleportListener implements Listener {

    private final HomeTeleportService teleportService;
    private final HomeService homeService;

    public HomeTeleportListener(HomeTeleportService teleportService, HomeService homeService) {
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.homeService = Objects.requireNonNull(homeService, "homeService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        if (!teleportService.hasActiveTeleport(player.getUniqueId())) {
            return;
        }

        Location from = event.getFrom();
        Location to = event.getTo();
        if (to == null) {
            return;
        }

        // Quick check: ignore if block coordinates didn't change and sub-block movement is tiny
        if (from.getX() == to.getX() && from.getY() == to.getY() && from.getZ() == to.getZ()) {
            return;
        }

        teleportService.handlePlayerMove(player, to);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (teleportService.hasActiveTeleport(player.getUniqueId())) {
                teleportService.cancelTeleport(player.getUniqueId(), true, "homes.teleport.cancelled-damage");
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer();
        teleportService.cancelTeleport(player.getUniqueId(), false);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        teleportService.cancelTeleport(player.getUniqueId(), false);
        homeService.invalidateCache(player.getUniqueId());
    }
}
