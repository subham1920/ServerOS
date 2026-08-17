package net.serveros.modules.spawn.listener;

import net.serveros.modules.spawn.service.SpawnProtectionService;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

import java.util.Objects;

/**
 * Listener detecting players falling below the configured void threshold and triggering safe rescue.
 */
public class SpawnVoidListener implements Listener {

    private final SpawnProtectionService protectionService;

    public SpawnVoidListener(SpawnProtectionService protectionService) {
        this.protectionService = Objects.requireNonNull(protectionService, "protectionService cannot be null");
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onPlayerMove(PlayerMoveEvent event) {
        if (!protectionService.isVoidProtectionEnabled()) return;

        Location to = event.getTo();
        if (to == null) return;

        if (to.getY() < protectionService.getVoidThreshold()) {
            Player player = event.getPlayer();
            protectionService.attemptVoidRescue(player);
        }
    }
}
