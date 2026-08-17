package net.serveros.modules.utilities.model;

import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;

/**
 * Record tracking an active scheduled server restart or shutdown.
 */
public record RestartTask(
        boolean isRestart, // true = restart, false = shutdown
        int initialSeconds,
        long scheduledAt,
        UUID initiatorUuid,
        String initiatorName,
        String reason,
        BukkitTask bukkitTask
) {

    public long getTargetTimeMillis() {
        return scheduledAt + (initialSeconds * 1000L);
    }

    public int getRemainingSeconds() {
        long diff = getTargetTimeMillis() - System.currentTimeMillis();
        return Math.max(0, (int) Math.ceil(diff / 1000.0));
    }
}
