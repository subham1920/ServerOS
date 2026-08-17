package net.serveros.core.location;

import net.serveros.ServerOSPlugin;
import net.serveros.core.util.ValidationUtils;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Service for location validation, serialization, and safe teleport position calculations.
 */
public class LocationService {

    private final ServerOSPlugin plugin;

    public LocationService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    /**
     * Serializes a Bukkit {@link Location} to a persistent Map representation.
     *
     * @param location Bukkit location
     * @return Map containing serialized coordinates
     */
    public Map<String, Object> serialize(Location location) {
        if (location == null || location.getWorld() == null) {
            return Map.of();
        }
        Map<String, Object> map = new HashMap<>();
        map.put("world", location.getWorld().getName());
        map.put("x", location.getX());
        map.put("y", location.getY());
        map.put("z", location.getZ());
        map.put("yaw", (double) location.getYaw());
        map.put("pitch", (double) location.getPitch());
        return map;
    }

    /**
     * Deserializes a persistent Map representation into a Bukkit {@link Location}.
     *
     * @param map Map containing coordinates
     * @return Deserialized Location or null if world is not loaded/invalid
     */
    public Location deserialize(Map<String, Object> map) {
        if (map == null || !map.containsKey("world") || !map.containsKey("x") || !map.containsKey("y") || !map.containsKey("z")) {
            return null;
        }

        String worldName = String.valueOf(map.get("world"));
        World world = plugin.getServer().getWorld(worldName);
        if (world == null) {
            return null;
        }

        try {
            double x = ((Number) map.get("x")).doubleValue();
            double y = ((Number) map.get("y")).doubleValue();
            double z = ((Number) map.get("z")).doubleValue();
            float yaw = map.containsKey("yaw") ? ((Number) map.get("yaw")).floatValue() : 0.0f;
            float pitch = map.containsKey("pitch") ? ((Number) map.get("pitch")).floatValue() : 0.0f;

            if (!ValidationUtils.isValidCoordinates(x, y, z)) {
                return null;
            }

            return new Location(world, x, y, z, yaw, pitch);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Checks if a location is safe for player teleportation.
     *
     * @param loc Location to inspect
     * @return true if location is safe from suffocation/lava/void
     */
    public boolean isSafeLocation(Location loc) {
        if (loc == null || loc.getWorld() == null) {
            return false;
        }

        World world = loc.getWorld();
        int blockX = loc.getBlockX();
        int blockY = loc.getBlockY();
        int blockZ = loc.getBlockZ();

        if (blockY < world.getMinHeight() || blockY > world.getMaxHeight() - 2) {
            return false;
        }

        Block feet = world.getBlockAt(blockX, blockY, blockZ);
        Block head = world.getBlockAt(blockX, blockY + 1, blockZ);
        Block ground = world.getBlockAt(blockX, blockY - 1, blockZ);

        // Feet and head should not be solid or hazardous
        if (feet.isSolid() || isHazardous(feet.getType()) || head.isSolid() || isHazardous(head.getType())) {
            return false;
        }

        // Ground must be solid and not hazardous
        return ground.isSolid() && !isHazardous(ground.getType());
    }

    private boolean isHazardousOrSolid(Material material) {
        return material.isSolid() || isHazardous(material);
    }

    private boolean isHazardous(Material material) {
        return material == Material.LAVA || material == Material.FIRE || material == Material.SOUL_FIRE ||
                material == Material.MAGMA_BLOCK || material == Material.CAMPFIRE || material == Material.SOUL_CAMPFIRE ||
                material == Material.WITHER_ROSE || material == Material.CACTUS || material == Material.SWEET_BERRY_BUSH;
    }
}
