package net.serveros.modules.utilities.service;

import net.serveros.ServerOSPlugin;
import org.bukkit.World;

import java.util.Objects;

/**
 * Service managing world weather states (Sun, Rain, Thunder/Storm) and durations.
 */
public class WeatherService {

    public enum WeatherType {
        CLEAR("Sun / Clear"),
        RAIN("Rain"),
        STORM("Thunderstorm");

        private final String displayName;

        WeatherType(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public static WeatherType fromString(String str) {
            if (str == null) return null;
            return switch (str.toLowerCase()) {
                case "clear", "sun", "sunny", "daylight" -> CLEAR;
                case "rain", "rainy", "downpour" -> RAIN;
                case "storm", "thunder", "thunderstorm" -> STORM;
                default -> null;
            };
        }
    }

    private final ServerOSPlugin plugin;

    public WeatherService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void setWeather(World world, WeatherType type, int durationSeconds) {
        Objects.requireNonNull(world, "world cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        int ticks = Math.max(20, durationSeconds * 20);

        if (plugin.getServer().isPrimaryThread()) {
            applyWeather(world, type, ticks);
        } else {
            plugin.getServer().getScheduler().runTask(plugin, () -> applyWeather(world, type, ticks));
        }
    }

    private void applyWeather(World world, WeatherType type, int ticks) {
        switch (type) {
            case CLEAR -> {
                world.setStorm(false);
                world.setThundering(false);
                world.setClearWeatherDuration(ticks);
                world.setWeatherDuration(0);
                world.setThunderDuration(0);
            }
            case RAIN -> {
                world.setStorm(true);
                world.setThundering(false);
                world.setWeatherDuration(ticks);
                world.setThunderDuration(0);
            }
            case STORM -> {
                world.setStorm(true);
                world.setThundering(true);
                world.setWeatherDuration(ticks);
                world.setThunderDuration(ticks);
            }
        }
    }

    public WeatherType getCurrentWeather(World world) {
        Objects.requireNonNull(world, "world cannot be null");
        if (world.isThundering()) {
            return WeatherType.STORM;
        } else if (world.hasStorm()) {
            return WeatherType.RAIN;
        } else {
            return WeatherType.CLEAR;
        }
    }
}
