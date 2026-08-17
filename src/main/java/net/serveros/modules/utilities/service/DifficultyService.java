package net.serveros.modules.utilities.service;

import net.serveros.ServerOSPlugin;
import org.bukkit.Difficulty;
import org.bukkit.World;

import java.util.Objects;

/**
 * Service managing world difficulty configuration.
 */
public class DifficultyService {

    private final ServerOSPlugin plugin;

    public DifficultyService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void setDifficulty(World world, Difficulty difficulty) {
        Objects.requireNonNull(world, "world cannot be null");
        Objects.requireNonNull(difficulty, "difficulty cannot be null");

        if (plugin.getServer().isPrimaryThread()) {
            world.setDifficulty(difficulty);
        } else {
            plugin.getServer().getScheduler().runTask(plugin, () -> world.setDifficulty(difficulty));
        }
    }

    public Difficulty getDifficulty(World world) {
        Objects.requireNonNull(world, "world cannot be null");
        return world.getDifficulty();
    }

    public Difficulty parseDifficulty(String str) {
        if (str == null) return null;
        return switch (str.toLowerCase()) {
            case "peaceful", "p", "0" -> Difficulty.PEACEFUL;
            case "easy", "e", "1" -> Difficulty.EASY;
            case "normal", "n", "2" -> Difficulty.NORMAL;
            case "hard", "h", "3" -> Difficulty.HARD;
            default -> null;
        };
    }
}
