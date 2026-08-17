package net.serveros.modules.spawn.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnRoutingMode;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing lightweight spawn radius protection and void-fall rescue mechanics.
 */
public class SpawnProtectionService {

    private static final long VOID_DEBOUNCE_MILLIS = 3000L;

    private final ServerOSPlugin plugin;
    private final SpawnService spawnService;
    private final SpawnAuthorizationService authorizationService;
    private final ServerOSLogger logger;

    private final Map<UUID, Long> voidRescueDebounce = new ConcurrentHashMap<>();

    public SpawnProtectionService(ServerOSPlugin plugin, SpawnService spawnService, SpawnAuthorizationService authorizationService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
        this.logger = new ServerOSLogger("Spawn:Protection");
    }

    public boolean isProtectionEnabled() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null && config.getBoolean("spawn.protection.enabled", false);
    }

    public int getProtectionRadius() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null ? config.getInt("spawn.protection.radius", 16) : 16;
    }

    public boolean isPreventBlockBreak() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config == null || config.getBoolean("spawn.protection.prevent-block-break", true);
    }

    public boolean isPreventBlockPlace() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config == null || config.getBoolean("spawn.protection.prevent-block-place", true);
    }

    public boolean isPreventPvp() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config == null || config.getBoolean("spawn.protection.prevent-pvp", true);
    }

    public boolean isPreventInteraction() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null && config.getBoolean("spawn.protection.prevent-interaction", false);
    }

    public boolean isVoidProtectionEnabled() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null && config.getBoolean("spawn.void-protection.enabled", false);
    }

    public double getVoidThreshold() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null ? config.getDouble("spawn.void-protection.y-threshold", -64.0) : -64.0;
    }

    public boolean isVoidProtectedWorld(World world) {
        if (world == null) return false;
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        if (config == null) return true;

        List<String> worlds = config.getStringList("spawn.void-protection.worlds");
        if (worlds == null || worlds.isEmpty()) {
            return true; // Enabled for all worlds if list is empty
        }
        return worlds.contains(world.getName()) || worlds.contains(world.getUID().toString());
    }

    /**
     * Checks if a location falls within the protected radius of any active spawn in that world.
     *
     * @param location Target block location
     * @return true if location is inside protected spawn radius
     */
    public boolean isProtectedLocation(Location location) {
        if (!isProtectionEnabled() || location == null || location.getWorld() == null) {
            return false;
        }

        int radius = getProtectionRadius();
        if (radius <= 0) return false;
        double radiusSq = (double) radius * radius;

        World world = location.getWorld();
        UUID worldUuid = world.getUID();

        // 1. Check world spawn
        var worldSpawn = spawnService.getWorldSpawn(worldUuid);
        if (worldSpawn.isPresent()) {
            SpawnPoint p = worldSpawn.get();
            if (isWithinRadiusSq(location, p.x(), p.z(), radiusSq)) {
                return true;
            }
        }

        // 2. Check global spawn if in this world
        var globalSpawn = spawnService.getGlobalSpawn();
        if (globalSpawn.isPresent() && worldUuid.equals(globalSpawn.get().worldUuid())) {
            SpawnPoint p = globalSpawn.get();
            if (isWithinRadiusSq(location, p.x(), p.z(), radiusSq)) {
                return true;
            }
        }

        // 3. Check native world spawn
        Location vanilla = world.getSpawnLocation();
        return isWithinRadiusSq(location, vanilla.getX(), vanilla.getZ(), radiusSq);
    }

    private boolean isWithinRadiusSq(Location loc, double targetX, double targetZ, double radiusSq) {
        double dx = loc.getX() - targetX;
        double dz = loc.getZ() - targetZ;
        return (dx * dx) + (dz * dz) <= radiusSq;
    }

    /**
     * Attempts to rescue a falling player from the void.
     *
     * @param player Target player
     * @return true if rescue was triggered
     */
    public boolean attemptVoidRescue(Player player) {
        if (!isVoidProtectionEnabled() || player == null || !player.isOnline()) {
            return false;
        }

        World world = player.getWorld();
        if (!isVoidProtectedWorld(world)) {
            return false;
        }

        long now = System.currentTimeMillis();
        Long last = voidRescueDebounce.get(player.getUniqueId());
        if (last != null && (now - last) < VOID_DEBOUNCE_MILLIS) {
            return false; // Still within debounce window
        }

        var resolved = spawnService.resolveSpawn(player, SpawnRoutingMode.GLOBAL_FIRST, true);
        if (!resolved.isTeleportable()) {
            return false;
        }

        voidRescueDebounce.put(player.getUniqueId(), now);

        // Reset fall and physics state
        player.setFallDistance(0.0f);
        player.setVelocity(new org.bukkit.util.Vector(0, 0, 0));

        if (player.isInsideVehicle()) {
            player.leaveVehicle();
        }
        player.eject();

        player.teleportAsync(resolved.location()).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;
                if (Boolean.TRUE.equals(success)) {
                    player.setFallDistance(0.0f);
                    player.setVelocity(new org.bukkit.util.Vector(0, 0, 0));

                    ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
                    boolean playSound = config == null || config.getBoolean("spawn.void-protection.play-sound", true);
                    if (playSound) {
                        try {
                            Sound sound = Sound.valueOf("ENTITY_ENDERMAN_TELEPORT");
                            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                        } catch (Throwable ignored) {}
                    }

                    plugin.getMessageService().send(player, "spawn.void-protection.rescued",
                            PlaceholderRegistry.of("world", world.getName())
                    );
                }
            });
        });

        return true;
    }

    public void clearDebounce(UUID playerUuid) {
        if (playerUuid != null) {
            voidRescueDebounce.remove(playerUuid);
        }
    }

    public void shutdown() {
        voidRescueDebounce.clear();
    }
}
