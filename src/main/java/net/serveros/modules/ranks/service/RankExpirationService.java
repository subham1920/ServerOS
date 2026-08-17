package net.serveros.modules.ranks.service;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.RankAssignment;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Service managing temporary rank expirations using a min-heap priority queue and one-shot timer.
 * Eliminates per-tick polling over large player sets.
 */
public class RankExpirationService {

    private final ServerOSPlugin plugin;
    private final PriorityQueue<RankAssignment> expirationQueue = new PriorityQueue<>(
            Comparator.comparingLong(RankAssignment::expirationTimestamp)
    );
    private final Map<UUID, RankAssignment> activeTemporaryAssignments = new ConcurrentHashMap<>();
    private BukkitTask nextTask;
    private Consumer<UUID> onExpireCallback;

    public RankExpirationService(ServerOSPlugin plugin) {
        this.plugin = plugin;
    }

    public void setOnExpireCallback(Consumer<UUID> callback) {
        this.onExpireCallback = callback;
    }

    public synchronized void registerAssignment(RankAssignment assignment) {
        if (assignment == null || assignment.isPermanent()) {
            if (assignment != null) {
                activeTemporaryAssignments.remove(assignment.playerUuid());
            }
            return;
        }

        activeTemporaryAssignments.put(assignment.playerUuid(), assignment);
        expirationQueue.removeIf(a -> a.playerUuid().equals(assignment.playerUuid()));
        expirationQueue.add(assignment);

        rescheduleNext();
    }

    public synchronized void removeAssignment(UUID playerUuid) {
        if (playerUuid == null) return;
        activeTemporaryAssignments.remove(playerUuid);
        expirationQueue.removeIf(a -> a.playerUuid().equals(playerUuid));
        rescheduleNext();
    }

    private synchronized void rescheduleNext() {
        if (nextTask != null && !nextTask.isCancelled()) {
            nextTask.cancel();
            nextTask = null;
        }

        if (expirationQueue.isEmpty() || plugin == null || plugin.getServer() == null) {
            return;
        }

        RankAssignment next = expirationQueue.peek();
        if (next == null) return;

        long now = System.currentTimeMillis();
        long delayMillis = Math.max(0, next.expirationTimestamp() - now);
        long delayTicks = Math.max(1, delayMillis / 50L);

        try {
            nextTask = plugin.getServer().getScheduler().runTaskLater(plugin, this::processExpirations, delayTicks);
        } catch (Throwable ignored) {
            // Can happen during tests or early boot
        }
    }

    public synchronized void processExpirations() {
        long now = System.currentTimeMillis();
        List<UUID> expiredPlayers = new ArrayList<>();

        while (!expirationQueue.isEmpty() && expirationQueue.peek().expirationTimestamp() <= now) {
            RankAssignment expired = expirationQueue.poll();
            if (expired != null) {
                activeTemporaryAssignments.remove(expired.playerUuid());
                expiredPlayers.add(expired.playerUuid());
            }
        }

        for (UUID uuid : expiredPlayers) {
            if (onExpireCallback != null) {
                onExpireCallback.accept(uuid);
            }
            if (plugin != null && plugin.getServer() != null) {
                Player player = plugin.getServer().getPlayer(uuid);
                if (player != null && player.isOnline()) {
                    plugin.getMessageService().send(player, "ranks.temporary.expired");
                }
            }
        }

        rescheduleNext();
    }

    public synchronized void shutdown() {
        if (nextTask != null && !nextTask.isCancelled()) {
            nextTask.cancel();
            nextTask = null;
        }
        expirationQueue.clear();
        activeTemporaryAssignments.clear();
    }
}
