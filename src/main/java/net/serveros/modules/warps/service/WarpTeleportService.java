package net.serveros.modules.warps.service;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpStatus;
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
 * Service managing warp teleportation warmups, movement/damage cancellation, destination safety validation, and cooldowns.
 */
public class WarpTeleportService {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private final Map<UUID, ActiveWarmup> activeWarmups = new ConcurrentHashMap<>();

    public WarpTeleportService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Warps:Teleport");
    }

    private static class ActiveWarmup {
        final Player player;
        final Warp warp;
        final Location startLocation;
        final BukkitTask task;
        final int initialSeconds;

        ActiveWarmup(Player player, Warp warp, Location startLocation, BukkitTask task, int initialSeconds) {
            this.player = player;
            this.warp = warp;
            this.startLocation = startLocation;
            this.task = task;
            this.initialSeconds = initialSeconds;
        }
    }

    public int getTeleportDelaySeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("warps");
        return config != null ? config.getInt("warps.teleport-delay-seconds", 5) : 5;
    }

    public boolean isCancelOnMovement() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("warps");
        return config != null ? config.getBoolean("warps.cancel-on-movement", true) : true;
    }

    public double getMovementThreshold() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("warps");
        return config != null ? config.getDouble("warps.movement-threshold", 0.1) : 0.1;
    }

    public boolean isCancelOnDamage() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("warps");
        return config != null ? config.getBoolean("warps.cancel-on-damage", true) : true;
    }

    public double getCooldownSeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("warps");
        return config != null ? config.getDouble("warps.cooldown-seconds", 0.0) : 0.0;
    }

    /**
     * Resolves the safety status of a warp destination.
     */
    public WarpStatus evaluateWarpStatus(Player player, Warp warp) {
        if (warp == null) return WarpStatus.UNSAFE_LOCATION;

        World world = plugin.getServer().getWorld(warp.worldUuid());
        if (world == null) {
            return WarpStatus.WORLD_UNAVAILABLE;
        }

        Location dest = new Location(world, warp.x(), warp.y(), warp.z(), warp.yaw(), warp.pitch());
        TeleportSafetyStatus coreStatus = plugin.getLocationService().checkSafety(dest);

        return switch (coreStatus) {
            case SAFE -> WarpStatus.AVAILABLE;
            case WORLD_UNAVAILABLE -> WarpStatus.WORLD_UNAVAILABLE;
            case UNSAFE_LAVA -> WarpStatus.UNSAFE_LAVA;
            case UNSAFE_FIRE -> WarpStatus.UNSAFE_FIRE;
            case UNSAFE_SUFFOCATION -> WarpStatus.UNSAFE_SUFFOCATION;
            case UNSAFE_VOID -> WarpStatus.UNSAFE_VOID;
            case UNSAFE_LOCATION -> WarpStatus.UNSAFE_LOCATION;
        };
    }

    /**
     * Initiates the teleport warmup for a warp.
     */
    public void startTeleport(Player player, Warp warp) {
        Objects.requireNonNull(player, "player cannot be null");
        Objects.requireNonNull(warp, "warp cannot be null");

        cancelWarmup(player.getUniqueId(), false);

        WarpStatus status = evaluateWarpStatus(player, warp);
        if (!status.isTeleportable()) {
            playSound(player, "unsafe-destination", Sound.ENTITY_VILLAGER_NO);
            plugin.getMessageService().send(player, status.getMessageKey(),
                    PlaceholderRegistry.of("warp", warp.name()),
                    PlaceholderRegistry.of("world", warp.worldName())
            );
            return;
        }

        boolean bypassWarmup = plugin.getPermissionService().hasPermission(player, "serveros.warps.teleport.bypass-warmup");
        int delay = getTeleportDelaySeconds();

        if (bypassWarmup || delay <= 0) {
            executeTeleport(player, warp);
            return;
        }

        Location startLoc = player.getLocation().clone();
        TagResolver warpTag = PlaceholderRegistry.of("warp", warp.name());
        TagResolver secondsTag = PlaceholderRegistry.of("seconds", delay);

        playSound(player, "teleport-started", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);
        plugin.getMessageService().send(player, "warps.teleport.warmup-started", warpTag, secondsTag);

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
                    plugin.getMessageService().send(player, "warps.teleport.countdown",
                            PlaceholderRegistry.of("warp", warp.name()),
                            PlaceholderRegistry.of("seconds", secondsLeft)
                    );
                } else {
                    cancelWarmup(player.getUniqueId(), false);
                    executeTeleport(player, warp);
                }
            }
        }, 20L, 20L);

        activeWarmups.put(player.getUniqueId(), new ActiveWarmup(player, warp, startLoc, task, delay));
    }

    private void executeTeleport(Player player, Warp warp) {
        if (!player.isOnline()) return;

        World world = plugin.getServer().getWorld(warp.worldUuid());
        if (world == null) {
            plugin.getMessageService().send(player, "warps.teleport.world-unavailable", PlaceholderRegistry.of("world", warp.worldName()));
            return;
        }

        Location dest = new Location(world, warp.x(), warp.y(), warp.z(), warp.yaw(), warp.pitch());
        WarpStatus status = evaluateWarpStatus(player, warp);

        if (!status.isTeleportable()) {
            playSound(player, "unsafe-destination", Sound.ENTITY_VILLAGER_NO);
            plugin.getMessageService().send(player, status.getMessageKey());
            return;
        }

        player.teleportAsync(dest).thenAccept(success -> {
            if (success) {
                playSound(player, "teleport-success", Sound.ENTITY_PLAYER_TELEPORT);
                plugin.getMessageService().send(player, "warps.teleport.success", PlaceholderRegistry.of("warp", warp.name()));

                double cd = getCooldownSeconds();
                if (cd > 0.0 && !plugin.getPermissionService().hasPermission(player, "serveros.warps.teleport.bypass-cooldown")) {
                    plugin.getCooldownService().setCooldownSeconds("warps:teleport", player.getUniqueId(), cd);
                }
            } else {
                plugin.getMessageService().send(player, "warps.teleport.failed", PlaceholderRegistry.of("warp", warp.name()));
            }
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
            playSound(player, "teleport-cancelled", Sound.UI_BUTTON_CLICK);
            plugin.getMessageService().send(player, "warps.teleport.cancelled-damage");
        }
    }

    public void cancelWarmup(UUID playerUuid, boolean notifyPlayer) {
        ActiveWarmup active = activeWarmups.remove(playerUuid);
        if (active != null) {
            active.task.cancel();
            if (notifyPlayer && active.player.isOnline()) {
                playSound(active.player, "teleport-cancelled", Sound.UI_BUTTON_CLICK);
                plugin.getMessageService().send(active.player, "warps.teleport.cancelled-movement");
            }
        }
    }

    public boolean hasActiveWarmup(UUID playerUuid) {
        return activeWarmups.containsKey(playerUuid);
    }

    @SuppressWarnings({"deprecation", "removal"})
    public void playSound(Player player, String configKey, Sound defaultSound) {
        if (player == null || !player.isOnline()) return;
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("warps");
        boolean enabled = config == null || config.getBoolean("warps.notifications.sounds." + configKey + ".enabled", true);
        if (!enabled) return;

        Sound sound = defaultSound;
        if (config != null) {
            String soundName = config.getString("warps.notifications.sounds." + configKey + ".sound", defaultSound.name());
            try {
                sound = Sound.valueOf(soundName.toUpperCase(Locale.ROOT));
            } catch (Exception ignored) {
            }
        }

        try {
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        for (ActiveWarmup active : activeWarmups.values()) {
            active.task.cancel();
        }
        activeWarmups.clear();
    }
}
