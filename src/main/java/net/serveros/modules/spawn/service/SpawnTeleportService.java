package net.serveros.modules.spawn.service;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.spawn.model.SpawnStatus;
import net.serveros.modules.spawn.model.SpawnType;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing spawn teleportation warmups, movement/damage cancellations,
 * destination clearance verification, vehicle dismounting, and async teleport execution.
 */
public class SpawnTeleportService {

    private final ServerOSPlugin plugin;
    private final SpawnAuthorizationService authorizationService;
    private final ServerOSLogger logger;
    private final Map<UUID, ActiveWarmup> activeWarmups = new ConcurrentHashMap<>();

    public SpawnTeleportService(ServerOSPlugin plugin, SpawnAuthorizationService authorizationService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
        this.logger = new ServerOSLogger("Spawn:Teleport");
    }

    private static class ActiveWarmup {
        final Player player;
        final Location destination;
        final SpawnType spawnType;
        final String spawnName;
        final Location startLocation;
        final BukkitTask task;
        final int initialSeconds;

        ActiveWarmup(Player player, Location destination, SpawnType spawnType, String spawnName, Location startLocation, BukkitTask task, int initialSeconds) {
            this.player = player;
            this.destination = destination;
            this.spawnType = spawnType;
            this.spawnName = spawnName;
            this.startLocation = startLocation;
            this.task = task;
            this.initialSeconds = initialSeconds;
        }
    }

    public int getTeleportDelaySeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null ? config.getInt("spawn.teleport.delay-seconds", 5) : 5;
    }

    public boolean isCancelOnMovement() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null ? config.getBoolean("spawn.teleport.cancel-on-movement", true) : true;
    }

    public double getMovementThreshold() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null ? config.getDouble("spawn.teleport.movement-threshold", 0.1) : 0.1;
    }

    public boolean isCancelOnDamage() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null ? config.getBoolean("spawn.teleport.cancel-on-damage", true) : true;
    }

    public double getCooldownSeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null ? config.getDouble("spawn.teleport.cooldown-seconds", 0.0) : 0.0;
    }

    /**
     * Initiates the teleport warmup for a spawn destination.
     *
     * @param player      Target player
     * @param destination Target Location
     * @param spawnType   Type of spawn point
     * @param spawnName   Informational spawn name
     */
    public void startTeleport(Player player, Location destination, SpawnType spawnType, String spawnName) {
        Objects.requireNonNull(player, "player cannot be null");
        Objects.requireNonNull(destination, "destination cannot be null");

        cancelWarmup(player.getUniqueId(), false);

        // Pre-validate safety
        TeleportSafetyStatus safety = plugin.getLocationService().checkSafety(destination);
        if (!safety.isSafe()) {
            SpawnStatus status = SpawnStatus.fromSafetyStatus(safety);
            playSound(player, "unsafe-destination", "ENTITY_VILLAGER_NO");
            World world = destination.getWorld();
            plugin.getMessageService().send(player, status.getMessageKey(),
                    PlaceholderRegistry.of("world", world != null ? world.getName() : "unknown"),
                    PlaceholderRegistry.of("spawn", spawnName != null ? spawnName : "Spawn")
            );
            return;
        }

        boolean bypassWarmup = authorizationService.canBypassWarmup(player);
        int delay = getTeleportDelaySeconds();

        if (bypassWarmup || delay <= 0) {
            executeTeleport(player, destination, spawnName);
            return;
        }

        Location startLoc = player.getLocation().clone();
        TagResolver spawnTag = PlaceholderRegistry.of("spawn", spawnName != null ? spawnName : "Spawn");
        TagResolver secondsTag = PlaceholderRegistry.of("seconds", delay);

        playSound(player, "teleport-started", "ENTITY_EXPERIENCE_ORB_PICKUP");
        plugin.getMessageService().send(player, "spawn.teleport.warmup-started", spawnTag, secondsTag);

        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
            int secondsLeft = delay;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancelWarmup(player.getUniqueId(), false);
                    return;
                }

                secondsLeft--;

                if (secondsLeft > 0) {
                    plugin.getMessageService().send(player, "spawn.teleport.countdown",
                            PlaceholderRegistry.of("spawn", spawnName != null ? spawnName : "Spawn"),
                            PlaceholderRegistry.of("seconds", secondsLeft)
                    );
                } else {
                    cancelWarmup(player.getUniqueId(), false);
                    executeTeleport(player, destination, spawnName);
                }
            }
        }, 20L, 20L);

        activeWarmups.put(player.getUniqueId(), new ActiveWarmup(player, destination, spawnType, spawnName, startLoc, task, delay));
    }

    /**
     * Executes the actual teleportation asynchronously with safety checks and vehicle dismounting.
     */
    public void executeTeleport(Player player, Location destination, String spawnName) {
        if (player == null || !player.isOnline()) return;

        World world = destination.getWorld();
        if (world == null) {
            plugin.getMessageService().send(player, "spawn.teleport.world-unavailable", PlaceholderRegistry.of("world", "unknown"));
            return;
        }

        TeleportSafetyStatus safety = plugin.getLocationService().checkSafety(destination);
        if (!safety.isSafe()) {
            SpawnStatus status = SpawnStatus.fromSafetyStatus(safety);
            playSound(player, "unsafe-destination", "ENTITY_VILLAGER_NO");
            plugin.getMessageService().send(player, status.getMessageKey(),
                    PlaceholderRegistry.of("world", world.getName()),
                    PlaceholderRegistry.of("spawn", spawnName != null ? spawnName : "Spawn")
            );
            return;
        }

        // Safely dismount vehicle/passengers before async teleportation
        if (player.isInsideVehicle()) {
            player.leaveVehicle();
        }
        player.eject();

        player.teleportAsync(destination).thenAccept(success -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;

                if (Boolean.TRUE.equals(success)) {
                    playSound(player, "teleport-success", "ENTITY_PLAYER_TELEPORT");
                    plugin.getMessageService().send(player, "spawn.teleport.success",
                            PlaceholderRegistry.of("spawn", spawnName != null ? spawnName : "Spawn"),
                            PlaceholderRegistry.of("world", world.getName())
                    );

                    double cd = getCooldownSeconds();
                    if (cd > 0.0 && !plugin.getPermissionService().hasPermission(player, "serveros.spawn.teleport.bypass-cooldown")) {
                        plugin.getCooldownService().setCooldownSeconds("spawn:teleport", player.getUniqueId(), cd);
                    }
                } else {
                    playSound(player, "unsafe-destination", "ENTITY_VILLAGER_NO");
                    plugin.getMessageService().send(player, "spawn.teleport.failed",
                            PlaceholderRegistry.of("spawn", spawnName != null ? spawnName : "Spawn")
                    );
                }
            });
        }).exceptionally(ex -> {
            logger.warning("Error during async spawn teleport for " + player.getName() + ": " + ex.getMessage());
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (player.isOnline()) {
                    plugin.getMessageService().send(player, "spawn.teleport.failed",
                            PlaceholderRegistry.of("spawn", spawnName != null ? spawnName : "Spawn")
                    );
                }
            });
            return null;
        });
    }

    public void handlePlayerMove(Player player, Location to) {
        if (!isCancelOnMovement()) return;

        ActiveWarmup active = activeWarmups.get(player.getUniqueId());
        if (active == null || to == null) return;

        Location start = active.startLocation;
        if (!Objects.equals(start.getWorld(), to.getWorld())) {
            cancelWarmup(player.getUniqueId(), true);
            return;
        }

        // Positional movement check only (ignoring yaw and pitch)
        double dx = to.getX() - start.getX();
        double dy = to.getY() - start.getY();
        double dz = to.getZ() - start.getZ();
        double distSq = (dx * dx) + (dy * dy) + (dz * dz);

        double threshold = getMovementThreshold();
        if (distSq > (threshold * threshold)) {
            cancelWarmup(player.getUniqueId(), true);
        }
    }

    public void handlePlayerDamage(Player player) {
        if (!isCancelOnDamage()) return;

        ActiveWarmup active = activeWarmups.remove(player.getUniqueId());
        if (active != null) {
            active.task.cancel();
            playSound(player, "teleport-cancelled", "UI_BUTTON_CLICK");
            plugin.getMessageService().send(player, "spawn.teleport.cancelled-damage");
        }
    }

    public void cancelWarmup(UUID playerUuid, boolean notifyPlayer) {
        ActiveWarmup active = activeWarmups.remove(playerUuid);
        if (active != null) {
            active.task.cancel();
            if (notifyPlayer && active.player.isOnline()) {
                playSound(active.player, "teleport-cancelled", "UI_BUTTON_CLICK");
                plugin.getMessageService().send(active.player, "spawn.teleport.cancelled-movement");
            }
        }
    }

    public boolean hasActiveWarmup(UUID playerUuid) {
        return activeWarmups.containsKey(playerUuid);
    }

    @SuppressWarnings({"deprecation", "removal"})
    public void playSound(Player player, String configKey, String defaultSoundName) {
        if (player == null || !player.isOnline()) return;
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        boolean enabled = config == null || config.getBoolean("spawn.notifications.sounds." + configKey + ".enabled", true);
        if (!enabled) return;

        try {
            String soundName = (config != null) ? config.getString("spawn.notifications.sounds." + configKey + ".sound", defaultSoundName) : defaultSoundName;
            Sound sound = Sound.valueOf(soundName.toUpperCase(Locale.ROOT));
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (Throwable ignored) {
        }
    }

    public void shutdown() {
        for (ActiveWarmup active : activeWarmups.values()) {
            active.task.cancel();
        }
        activeWarmups.clear();
    }
}
