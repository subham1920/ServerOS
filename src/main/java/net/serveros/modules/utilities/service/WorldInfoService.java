package net.serveros.modules.utilities.service;

import net.serveros.ServerOSPlugin;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.WorldBorder;

import java.util.Objects;

/**
 * Service extracting and formatting world metadata, environment state, and secure seed inspection.
 */
public class WorldInfoService {

    private final ServerOSPlugin plugin;

    public WorldInfoService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public record WorldMetadata(
            String name,
            String uuid,
            String environment,
            String difficulty,
            long timeTicks,
            String weather,
            int loadedChunks,
            int entityCount,
            Location spawnLocation,
            double borderSize,
            String seedString
    ) {}

    public WorldMetadata getWorldMetadata(World world, boolean canViewSeed) {
        Objects.requireNonNull(world, "world cannot be null");

        String name = world.getName();
        String uuid = world.getUID().toString();
        String env = world.getEnvironment().name();
        String diff = world.getDifficulty().name();
        long time = world.getTime();

        String weather;
        if (world.isThundering()) {
            weather = "Thunderstorm";
        } else if (world.hasStorm()) {
            weather = "Raining";
        } else {
            weather = "Clear / Sunny";
        }

        int chunks = world.getLoadedChunks().length;
        int entities = world.getEntityCount();
        Location spawn = world.getSpawnLocation();

        WorldBorder border = world.getWorldBorder();
        double borderSize = border.getSize();

        String seed = canViewSeed ? String.valueOf(world.getSeed()) : "Protected";

        return new WorldMetadata(name, uuid, env, diff, time, weather, chunks, entities, spawn, borderSize, seed);
    }
}
