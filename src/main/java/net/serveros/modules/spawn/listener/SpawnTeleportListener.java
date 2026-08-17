package net.serveros.modules.spawn.listener;

import net.serveros.modules.spawn.service.SpawnProtectionService;
import net.serveros.modules.spawn.service.SpawnTeleportService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;

/**
 * Listener monitoring player positional displacement, damage, and disconnects during spawn teleport warmups.
 */
public class SpawnTeleportListener implements Listener {

    private final SpawnTeleportService teleportService;
    private final SpawnProtectionService protectionService;

    public SpawnTeleportListener(SpawnTeleportService teleportService, SpawnProtectionService protectionService) {
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.protectionService = Objects.requireNonNull(protectionService, "protectionService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!event.hasChangedPosition()) return;
        teleportService.handlePlayerMove(event.getPlayer(), event.getTo());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            teleportService.handlePlayerDamage(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        teleportService.cancelWarmup(player.getUniqueId(), false);
        protectionService.clearDebounce(player.getUniqueId());
    }
}
