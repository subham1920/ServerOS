package net.serveros.modules.tpa.service;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaType;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing TPA teleport warmups, positional movement monitoring, damage cancellation, and cooldown enforcement.
 */
public class TpaTeleportService {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private final Map<UUID, ActiveWarmup> activeWarmups = new ConcurrentHashMap<>();

    public TpaTeleportService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("TPA:Teleport");
    }

    private static class ActiveWarmup {
        final Player teleportingPlayer;
        final Player destinationPlayer;
        final Location startLocation;
        final BukkitTask task;
        final int initialSeconds;

        ActiveWarmup(Player teleportingPlayer, Player destinationPlayer, Location startLocation, BukkitTask task, int initialSeconds) {
            this.teleportingPlayer = teleportingPlayer;
            this.destinationPlayer = destinationPlayer;
            this.startLocation = startLocation;
            this.task = task;
            this.initialSeconds = initialSeconds;
        }
    }

    public int getTeleportDelaySeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        return config != null ? config.getInt("tpa.teleport-delay-seconds", 5) : 5;
    }

    public boolean isCancelOnMovement() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        return config != null ? config.getBoolean("tpa.cancel-on-movement", true) : true;
    }

    public double getMovementThreshold() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        return config != null ? config.getDouble("tpa.movement-threshold", 0.1) : 0.1;
    }

    public boolean isCancelOnDamage() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        return config != null ? config.getBoolean("tpa.cancel-on-damage", true) : true;
    }

    public double getTeleportCooldownSeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        return config != null ? config.getDouble("tpa.cooldown-seconds", 30.0) : 30.0;
    }

    /**
     * Starts the teleport warmup for an accepted TPA request.
     *
     * @param request   Accepted request
     * @param requester Requesting player
     * @param target    Target player
     */
    public void startTeleportWarmup(TpaRequest request, Player requester, Player target) {
        Player teleportingPlayer = request.getType() == TpaType.TO_PLAYER ? requester : target;
        Player destinationPlayer = request.getType() == TpaType.TO_PLAYER ? target : requester;

        // Cancel any ongoing warmup for the teleporting player
        cancelWarmup(teleportingPlayer.getUniqueId(), false);

        // Pre-validate destination safety
        TeleportSafetyStatus safety = plugin.getLocationService().checkSafety(destinationPlayer.getLocation());
        if (!safety.isSafe()) {
            plugin.getMessageService().send(teleportingPlayer, safety.getMessageKey());
            plugin.getMessageService().send(destinationPlayer, "tpa.teleport.destination-unsafe");
            return;
        }

        boolean bypassWarmup = plugin.getPermissionService().hasPermission(teleportingPlayer, "serveros.tpa.bypass-warmup");
        int delay = getTeleportDelaySeconds();

        if (bypassWarmup || delay <= 0) {
            executeTeleport(teleportingPlayer, destinationPlayer);
            return;
        }

        Location startLoc = teleportingPlayer.getLocation().clone();
        TagResolver destTag = PlaceholderRegistry.of("player", destinationPlayer.getName());
        TagResolver secondsTag = PlaceholderRegistry.of("seconds", delay);

        plugin.getMessageService().send(teleportingPlayer, "tpa.teleport.warmup-started", destTag, secondsTag);

        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
            int secondsLeft = delay;

            @Override
            public void run() {
                if (!teleportingPlayer.isOnline() || !destinationPlayer.isOnline()) {
                    cancelWarmup(teleportingPlayer.getUniqueId(), false);
                    return;
                }

                secondsLeft--;

                if (secondsLeft > 0) {
                    plugin.getMessageService().send(teleportingPlayer, "tpa.teleport.countdown",
                            PlaceholderRegistry.of("player", destinationPlayer.getName()),
                            PlaceholderRegistry.of("seconds", secondsLeft)
                    );
                } else {
                    cancelWarmup(teleportingPlayer.getUniqueId(), false);
                    executeTeleport(teleportingPlayer, destinationPlayer);
                }
            }
        }, 20L, 20L);

        activeWarmups.put(teleportingPlayer.getUniqueId(), new ActiveWarmup(teleportingPlayer, destinationPlayer, startLoc, task, delay));
    }

    private void executeTeleport(Player teleportingPlayer, Player destinationPlayer) {
        if (!teleportingPlayer.isOnline() || !destinationPlayer.isOnline()) {
            return;
        }

        Location destination = destinationPlayer.getLocation();
        TeleportSafetyStatus finalSafety = plugin.getLocationService().checkSafety(destination);
        if (!finalSafety.isSafe()) {
            plugin.getMessageService().send(teleportingPlayer, finalSafety.getMessageKey());
            plugin.getMessageService().send(destinationPlayer, "tpa.teleport.destination-unsafe");
            return;
        }

        teleportingPlayer.teleportAsync(destination).thenAccept(success -> {
            if (success) {
                plugin.getMessageService().send(teleportingPlayer, "tpa.teleport.success", PlaceholderRegistry.of("player", destinationPlayer.getName()));
                plugin.getMessageService().send(destinationPlayer, "tpa.teleport.target-arrived", PlaceholderRegistry.of("player", teleportingPlayer.getName()));

                // Assign cooldown to the player who teleported
                if (!plugin.getPermissionService().hasPermission(teleportingPlayer, "serveros.tpa.bypass-cooldown")) {
                    plugin.getCooldownService().setCooldownSeconds("tpa:teleport", teleportingPlayer.getUniqueId(), getTeleportCooldownSeconds());
                }
            } else {
                plugin.getMessageService().send(teleportingPlayer, "tpa.teleport.failed");
            }
        });
    }

    /**
     * Handles positional movement during warmup.
     *
     * @param player Target player
     * @param to     Destination movement location
     */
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

    /**
     * Cancels an active warmup.
     *
     * @param playerUuid    Player UUID
     * @param notifyPlayer  Whether to notify the player of movement cancellation
     */
    public void cancelWarmup(UUID playerUuid, boolean notifyPlayer) {
        ActiveWarmup active = activeWarmups.remove(playerUuid);
        if (active != null) {
            active.task.cancel();
            if (notifyPlayer && active.teleportingPlayer.isOnline()) {
                plugin.getMessageService().send(active.teleportingPlayer, "tpa.teleport.cancelled-movement");
                if (active.destinationPlayer.isOnline()) {
                    plugin.getMessageService().send(active.destinationPlayer, "tpa.teleport.cancelled-other-moved", PlaceholderRegistry.of("player", active.teleportingPlayer.getName()));
                }
            }
        }
    }

    public void handlePlayerDamage(Player player) {
        if (!isCancelOnDamage()) return;

        ActiveWarmup active = activeWarmups.remove(player.getUniqueId());
        if (active != null) {
            active.task.cancel();
            if (active.teleportingPlayer.isOnline()) {
                plugin.getMessageService().send(active.teleportingPlayer, "tpa.teleport.cancelled-damage");
            }
            if (active.destinationPlayer.isOnline()) {
                plugin.getMessageService().send(active.destinationPlayer, "tpa.teleport.cancelled-other-damaged", PlaceholderRegistry.of("player", active.teleportingPlayer.getName()));
            }
        }
    }

    public boolean hasActiveWarmup(UUID playerUuid) {
        return activeWarmups.containsKey(playerUuid);
    }

    public void shutdown() {
        for (ActiveWarmup active : activeWarmups.values()) {
            active.task.cancel();
        }
        activeWarmups.clear();
    }
}
