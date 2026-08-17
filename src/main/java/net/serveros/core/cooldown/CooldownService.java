package net.serveros.core.cooldown;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * High-performance, thread-safe cooldown manager for commands, abilities, and teleport requests.
 */
public class CooldownService {

    private final Map<String, Map<UUID, Long>> cooldowns = new ConcurrentHashMap<>();

    /**
     * Checks if a target is currently on cooldown for a given category.
     *
     * @param category Cooldown category (e.g. "tpa", "home", "command:warp")
     * @param target   Target UUID
     * @return true if currently on cooldown
     */
    public boolean isOnCooldown(String category, UUID target) {
        if (category == null || target == null) {
            return false;
        }
        Map<UUID, Long> categoryMap = cooldowns.get(category.toLowerCase());
        if (categoryMap == null) {
            return false;
        }
        Long expiresAt = categoryMap.get(target);
        if (expiresAt == null) {
            return false;
        }
        if (System.currentTimeMillis() >= expiresAt) {
            categoryMap.remove(target);
            return false;
        }
        return true;
    }

    /**
     * Gets the remaining cooldown in milliseconds.
     *
     * @param category Cooldown category
     * @param target   Target UUID
     * @return Remaining milliseconds or 0 if expired / not on cooldown
     */
    public long getRemainingMillis(String category, UUID target) {
        if (category == null || target == null) {
            return 0;
        }
        Map<UUID, Long> categoryMap = cooldowns.get(category.toLowerCase());
        if (categoryMap == null) {
            return 0;
        }
        Long expiresAt = categoryMap.get(target);
        if (expiresAt == null) {
            return 0;
        }
        long remaining = expiresAt - System.currentTimeMillis();
        if (remaining <= 0) {
            categoryMap.remove(target);
            return 0;
        }
        return remaining;
    }

    /**
     * Gets the remaining cooldown in seconds.
     *
     * @param category Cooldown category
     * @param target   Target UUID
     * @return Remaining seconds
     */
    public double getRemainingSeconds(String category, UUID target) {
        long millis = getRemainingMillis(category, target);
        return Math.max(0.0, millis / 1000.0);
    }

    /**
     * Sets a cooldown duration for a target.
     *
     * @param category Cooldown category
     * @param target   Target UUID
     * @param duration Duration of cooldown
     */
    public void setCooldown(String category, UUID target, Duration duration) {
        Objects.requireNonNull(category, "category cannot be null");
        Objects.requireNonNull(target, "target cannot be null");
        Objects.requireNonNull(duration, "duration cannot be null");

        if (duration.isZero() || duration.isNegative()) {
            resetCooldown(category, target);
            return;
        }

        long expiresAt = System.currentTimeMillis() + duration.toMillis();
        cooldowns.computeIfAbsent(category.toLowerCase(), k -> new ConcurrentHashMap<>()).put(target, expiresAt);
    }

    /**
     * Sets a cooldown duration in seconds for a target.
     *
     * @param category Cooldown category
     * @param target   Target UUID
     * @param seconds  Cooldown in seconds
     */
    public void setCooldownSeconds(String category, UUID target, double seconds) {
        setCooldown(category, target, Duration.ofMillis((long) (seconds * 1000.0)));
    }

    /**
     * Resets/removes a cooldown for a target.
     *
     * @param category Cooldown category
     * @param target   Target UUID
     */
    public void resetCooldown(String category, UUID target) {
        if (category == null || target == null) {
            return;
        }
        Map<UUID, Long> categoryMap = cooldowns.get(category.toLowerCase());
        if (categoryMap != null) {
            categoryMap.remove(target);
        }
    }

    /**
     * Clears all cooldowns in a given category.
     *
     * @param category Category to clear
     */
    public void clearCategory(String category) {
        if (category != null) {
            cooldowns.remove(category.toLowerCase());
        }
    }

    /**
     * Removes expired entries across all categories.
     */
    public void cleanExpired() {
        long now = System.currentTimeMillis();
        for (Map<UUID, Long> categoryMap : cooldowns.values()) {
            categoryMap.entrySet().removeIf(entry -> now >= entry.getValue());
        }
    }
}
