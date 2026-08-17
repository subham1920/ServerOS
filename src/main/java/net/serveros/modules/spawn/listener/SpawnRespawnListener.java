package net.serveros.modules.spawn.listener;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.spawn.model.SpawnRoutingMode;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerRespawnEvent;

import java.util.Objects;

/**
 * Listener managing player respawn destination resolution and post-respawn handling.
 */
public class SpawnRespawnListener implements Listener {

    private final ServerOSPlugin plugin;
    private final SpawnService spawnService;

    public SpawnRespawnListener(ServerOSPlugin plugin, SpawnService spawnService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();

        // 1. Bed Respawn Preservation
        if (event.isBedSpawn() && !spawnService.isOverrideBedSpawn()) {
            return;
        }

        // 2. Nether Anchor Respawn Preservation
        if (event.isAnchorSpawn() && !spawnService.isOverrideAnchorSpawn()) {
            return;
        }

        // 3. ServerOS Spawn Routing
        SpawnRoutingMode mode = spawnService.isForceServerSpawnOnRespawn()
                ? SpawnRoutingMode.GLOBAL_FIRST
                : spawnService.getRoutingMode();

        var resolved = spawnService.resolveSpawn(player, mode, true);
        if (resolved.isTeleportable()) {
            event.setRespawnLocation(resolved.location());
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerPostRespawn(PlayerPostRespawnEvent event) {
        Player player = event.getPlayer();
        if (player == null || !player.isOnline()) return;

        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        boolean playSound = config != null && config.getBoolean("spawn.notifications.sounds.respawn.enabled", false);
        if (playSound) {
            try {
                Sound sound = Sound.valueOf("ENTITY_PLAYER_LEVELUP");
                player.playSound(player.getLocation(), sound, 0.8f, 1.2f);
            } catch (Throwable ignored) {}
        }
    }
}
