package net.serveros.modules.utilities.service;

import net.serveros.ServerOSPlugin;
import org.bukkit.World;

import java.util.Objects;

/**
 * Service managing world time presets, explicit ticks, and delta adjustments.
 */
public class TimeService {

    public enum TimePreset {
        DAY(1000L, "Day"),
        NOON(6000L, "Noon"),
        AFTERNOON(9000L, "Afternoon"),
        SUNSET(12000L, "Sunset"),
        NIGHT(13000L, "Night"),
        MIDNIGHT(18000L, "Midnight"),
        SUNRISE(23000L, "Sunrise");

        private final long ticks;
        private final String displayName;

        TimePreset(long ticks, String displayName) {
            this.ticks = ticks;
            this.displayName = displayName;
        }

        public long getTicks() {
            return ticks;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static TimePreset fromString(String str) {
            if (str == null) return null;
            for (TimePreset preset : values()) {
                if (preset.name().equalsIgnoreCase(str) || preset.displayName.equalsIgnoreCase(str)) {
                    return preset;
                }
            }
            return null;
        }
    }

    private final ServerOSPlugin plugin;

    public TimeService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void setTime(World world, long ticks) {
        Objects.requireNonNull(world, "world cannot be null");
        long normalized = normalizeTicks(ticks);
        if (plugin.getServer().isPrimaryThread()) {
            world.setTime(normalized);
        } else {
            plugin.getServer().getScheduler().runTask(plugin, () -> world.setTime(normalized));
        }
    }

    public void addTime(World world, long deltaTicks) {
        Objects.requireNonNull(world, "world cannot be null");
        if (plugin.getServer().isPrimaryThread()) {
            long current = world.getTime();
            world.setTime(normalizeTicks(current + deltaTicks));
        } else {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                long current = world.getTime();
                world.setTime(normalizeTicks(current + deltaTicks));
            });
        }
    }

    public long getTime(World world) {
        Objects.requireNonNull(world, "world cannot be null");
        return world.getTime();
    }

    public static long normalizeTicks(long ticks) {
        long modulo = ticks % 24000L;
        return (modulo < 0) ? modulo + 24000L : modulo;
    }
}
