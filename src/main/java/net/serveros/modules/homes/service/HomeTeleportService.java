package net.serveros.modules.homes.service;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeStatus;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing teleport warmups, positional movement monitoring, destination clearance checks, and teleport execution.
 */
public class HomeTeleportService {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private final Map<UUID, ActiveTeleport> activeTeleports = new ConcurrentHashMap<>();

    public HomeTeleportService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Homes:Teleport");
    }

    private static class ActiveTeleport {
        final Home home;
        final Location startLocation;
        final BukkitTask task;
        int remainingSeconds;

        ActiveTeleport(Home home, Location startLocation, BukkitTask task, int remainingSeconds) {
            this.home = home;
            this.startLocation = startLocation;
            this.task = task;
            this.remainingSeconds = remainingSeconds;
        }
    }

    public int getWarmupDelaySeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("homes");
        return config != null ? config.getInt("homes.teleport-delay-seconds", 5) : 5;
    }

    public boolean isCancelOnMovement() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("homes");
        return config != null ? config.getBoolean("homes.cancel-on-movement", true) : true;
    }

    public double getMovementThreshold() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("homes");
        return config != null ? config.getDouble("homes.movement-threshold", 0.1) : 0.1;
    }

    /**
     * Inspects the destination location for hazards, missing worlds, and collision clearance.
     *
     * @param home Home location to validate
     * @return HomeStatus assessment
     */
    public HomeStatus checkDestinationSafety(Home home) {
        if (home == null) {
            return HomeStatus.UNSAFE_LOCATION;
        }

        World world = plugin.getServer().getWorld(home.worldUuid());
        if (world == null) {
            return HomeStatus.WORLD_UNAVAILABLE;
        }

        Location dest = new Location(world, home.x(), home.y(), home.z(), home.yaw(), home.pitch());
        var locService = plugin.getLocationService() != null ? plugin.getLocationService() : new net.serveros.core.location.LocationService(plugin);
        var coreStatus = locService.checkSafety(dest);

        return switch (coreStatus) {
            case SAFE -> HomeStatus.SAFE;
            case WORLD_UNAVAILABLE -> HomeStatus.WORLD_UNAVAILABLE;
            case UNSAFE_LAVA -> HomeStatus.UNSAFE_LAVA;
            case UNSAFE_FIRE -> HomeStatus.UNSAFE_FIRE;
            case UNSAFE_SUFFOCATION -> HomeStatus.UNSAFE_SUFFOCATION;
            case UNSAFE_VOID -> HomeStatus.UNSAFE_VOID;
            case UNSAFE_LOCATION -> HomeStatus.UNSAFE_LOCATION;
        };
    }

    private boolean isHazardous(Material material) {
        return material == Material.LAVA || material == Material.FIRE || material == Material.SOUL_FIRE ||
                material == Material.MAGMA_BLOCK || material == Material.CAMPFIRE || material == Material.SOUL_CAMPFIRE ||
                material == Material.WITHER_ROSE || material == Material.CACTUS || material == Material.SWEET_BERRY_BUSH;
    }

    /**
     * Initiates a home teleport for a player, handling warmups and safety verification.
     *
     * @param player Target player
     * @param home   Destination home
     */
    public void startTeleport(Player player, Home home) {
        Objects.requireNonNull(player, "player cannot be null");
        Objects.requireNonNull(home, "home cannot be null");

        // Cancel any existing active teleport warmup
        cancelTeleport(player.getUniqueId(), false);

        // Pre-validate destination safety
        HomeStatus safetyStatus = checkDestinationSafety(home);
        if (!safetyStatus.isSafe()) {
            sendSafetyFailureMessage(player, home, safetyStatus);
            return;
        }

        boolean bypassWarmup = plugin.getPermissionService().hasPermission(player, "serveros.homes.teleport.bypass-warmup");
        int delay = getWarmupDelaySeconds();

        if (bypassWarmup || delay <= 0) {
            executeTeleport(player, home);
            return;
        }

        Location startLoc = player.getLocation().clone();
        TagResolver homeTag = PlaceholderRegistry.of("home", home.name());
        TagResolver secondsTag = PlaceholderRegistry.of("seconds", delay);

        plugin.getMessageService().send(player, "homes.teleport.warmup-started", homeTag, secondsTag);

        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
            int secondsLeft = delay;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    cancelTeleport(player.getUniqueId(), false);
                    return;
                }

                secondsLeft--;

                if (secondsLeft > 0) {
                    plugin.getMessageService().send(player, "homes.teleport.countdown",
                            PlaceholderRegistry.of("home", home.name()),
                            PlaceholderRegistry.of("seconds", secondsLeft)
                    );
                } else {
                    cancelTeleport(player.getUniqueId(), false);
                    executeTeleport(player, home);
                }
            }
        }, 20L, 20L);

        activeTeleports.put(player.getUniqueId(), new ActiveTeleport(home, startLoc, task, delay));
    }

    /**
     * Executes the actual teleportation on the server thread after final safety validation.
     *
     * @param player Target player
     * @param home   Destination home
     */
    private void executeTeleport(Player player, Home home) {
        HomeStatus finalSafety = checkDestinationSafety(home);
        if (!finalSafety.isSafe()) {
            sendSafetyFailureMessage(player, home, finalSafety);
            return;
        }

        World world = plugin.getServer().getWorld(home.worldUuid());
        Location destination = new Location(world, home.x(), home.y(), home.z(), home.yaw(), home.pitch());

        player.teleportAsync(destination).thenAccept(success -> {
            if (success) {
                plugin.getMessageService().send(player, "homes.teleport.success", PlaceholderRegistry.of("home", home.name()));
            } else {
                plugin.getMessageService().send(player, "homes.teleport.failed", PlaceholderRegistry.of("home", home.name()));
            }
        });
    }

    private void sendSafetyFailureMessage(Player player, Home home, HomeStatus status) {
        TagResolver homeTag = PlaceholderRegistry.of("home", home.name());
        TagResolver worldTag = PlaceholderRegistry.of("world", home.worldName());
        plugin.getMessageService().send(player, status.getMessageKey(), homeTag, worldTag);
    }

    /**
     * Handles player movement during warmup, checking if positional displacement exceeds the threshold.
     *
     * @param player Target player
     * @param to     New player location
     */
    public void handlePlayerMove(Player player, Location to) {
        if (!isCancelOnMovement()) {
            return;
        }

        ActiveTeleport active = activeTeleports.get(player.getUniqueId());
        if (active == null || to == null) {
            return;
        }

        Location start = active.startLocation;
        if (!Objects.equals(start.getWorld(), to.getWorld())) {
            cancelTeleport(player.getUniqueId(), true);
            return;
        }

        // Check positional movement only (X, Y, Z), ignoring yaw and pitch
        double dx = to.getX() - start.getX();
        double dy = to.getY() - start.getY();
        double dz = to.getZ() - start.getZ();
        double distSq = (dx * dx) + (dy * dy) + (dz * dz);

        double threshold = getMovementThreshold();
        if (distSq > (threshold * threshold)) {
            cancelTeleport(player.getUniqueId(), true);
        }
    }

    /**
     * Cancels an active teleport warmup.
     *
     * @param playerUuid    Player UUID
     * @param notifyPlayer  Whether to send a cancellation notice to the player
     */
    public void cancelTeleport(UUID playerUuid, boolean notifyPlayer) {
        cancelTeleport(playerUuid, notifyPlayer, "homes.teleport.cancelled-movement");
    }

    /**
     * Cancels an active teleport warmup with a specific notification message key.
     *
     * @param playerUuid    Player UUID
     * @param notifyPlayer  Whether to send a cancellation notice to the player
     * @param messageKey    The translation message key to send upon cancellation
     */
    public void cancelTeleport(UUID playerUuid, boolean notifyPlayer, String messageKey) {
        ActiveTeleport active = activeTeleports.remove(playerUuid);
        if (active != null) {
            active.task.cancel();
            if (notifyPlayer) {
                Player player = plugin.getServer().getPlayer(playerUuid);
                if (player != null && player.isOnline()) {
                    String key = (messageKey != null) ? messageKey : "homes.teleport.cancelled-movement";
                    plugin.getMessageService().send(player, key, PlaceholderRegistry.of("home", active.home.name()));
                }
            }
        }
    }

    public boolean hasActiveTeleport(UUID playerUuid) {
        return activeTeleports.containsKey(playerUuid);
    }

    public void shutdown() {
        for (ActiveTeleport active : activeTeleports.values()) {
            active.task.cancel();
        }
        activeTeleports.clear();
    }
}
