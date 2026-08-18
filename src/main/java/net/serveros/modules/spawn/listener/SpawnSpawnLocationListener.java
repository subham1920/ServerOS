package net.serveros.modules.spawn.listener;

import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.spawn.model.SpawnRoutingMode;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Objects;

/**
 * Listener managing player connection spawn locations and post-join welcome notifications.
 * Uses Paper 26.2 AsyncPlayerSpawnLocationEvent for initial spawn setting without undefined join teleports.
 */
public class SpawnSpawnLocationListener implements Listener {

    private final ServerOSPlugin plugin;
    private final SpawnService spawnService;

    public SpawnSpawnLocationListener(ServerOSPlugin plugin, SpawnService spawnService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onAsyncPlayerSpawnLocation(AsyncPlayerSpawnLocationEvent event) {
        if (!spawnService.isInitialized()) {
            spawnService.awaitReady();
        }

        World defaultWorld = event.getSpawnLocation() != null ? event.getSpawnLocation().getWorld() : null;

        // 1. First-Join Spawn Handling
        if (event.isNewPlayer() && spawnService.isFirstJoinEnabled()) {
            Location firstJoinLoc = spawnService.resolveFirstJoinLocation(defaultWorld);
            if (firstJoinLoc != null) {
                event.setSpawnLocation(firstJoinLoc);
                return;
            }
        }

        // 2. Force-Spawn-On-Join for returning players
        if (!event.isNewPlayer() && spawnService.isForceSpawnOnJoin()) {
            var globalSpawn = spawnService.getGlobalSpawn();
            if (globalSpawn.isPresent()) {
                Location loc = globalSpawn.get().toLocation(plugin.getServer());
                if (loc != null && plugin.getLocationService().isSafeLocation(loc)) {
                    event.setSpawnLocation(loc);
                    return;
                }
            }

            if (defaultWorld != null) {
                var worldSpawn = spawnService.getWorldSpawn(defaultWorld.getUID());
                if (worldSpawn.isPresent()) {
                    Location loc = worldSpawn.get().toLocation(plugin.getServer());
                    if (loc != null && plugin.getLocationService().isSafeLocation(loc)) {
                        event.setSpawnLocation(loc);
                    }
                }
            }
        }
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        if (!player.hasPlayedBefore() && spawnService.isFirstJoinEnabled()) {
            ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
            boolean sendWelcome = config == null || config.getBoolean("spawn.first-join.send-welcome-message", true);
            if (sendWelcome) {
                plugin.getMessageService().send(player, "spawn.first-join.welcome",
                        PlaceholderRegistry.of("player", player.getName())
                );
            }
        }
    }
}
