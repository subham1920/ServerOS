package net.serveros.modules.homes.model;

import net.serveros.core.util.ValidationUtils;
import org.bukkit.Location;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable domain record representing a player's home location.
 *
 * @param ownerUuid  Authoritative UUID of the owning player
 * @param name       Display name (case-preserved)
 * @param worldUuid  Authoritative UUID of the world
 * @param worldName  Display name of the world (informational metadata)
 * @param x          X coordinate
 * @param y          Y coordinate
 * @param z          Z coordinate
 * @param yaw        Yaw rotation angle
 * @param pitch      Pitch rotation angle
 * @param createdAt  Creation epoch millisecond timestamp
 */
public record Home(
        UUID ownerUuid,
        String name,
        UUID worldUuid,
        String worldName,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        long createdAt
) {
    public Home {
        Objects.requireNonNull(ownerUuid, "ownerUuid cannot be null");
        Objects.requireNonNull(name, "name cannot be null");
        Objects.requireNonNull(worldUuid, "worldUuid cannot be null");
        worldName = (worldName == null || worldName.isBlank()) ? "unknown" : worldName;
    }

    /**
     * Factory method creating a Home from a Bukkit Location.
     *
     * @param ownerUuid Owning player UUID
     * @param name      Home name
     * @param location  Bukkit location
     * @return New Home record
     */
    public static Home fromLocation(UUID ownerUuid, String name, Location location) {
        Objects.requireNonNull(location, "location cannot be null");
        World world = Objects.requireNonNull(location.getWorld(), "location world cannot be null");

        return new Home(
                ownerUuid,
                name.trim(),
                world.getUID(),
                world.getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch(),
                System.currentTimeMillis()
        );
    }

    /**
     * Normalized name for case-insensitive lookup and duplicate detection.
     *
     * @return Lowercase trimmed name
     */
    public String getNormalizedName() {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Serializes this Home to a map suitable for YAML or JSON storage.
     *
     * @return Persistent map representation
     */
    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("name", name);
        map.put("worldUuid", worldUuid.toString());
        map.put("worldName", worldName);
        map.put("x", x);
        map.put("y", y);
        map.put("z", z);
        map.put("yaw", (double) yaw);
        map.put("pitch", (double) pitch);
        map.put("createdAt", createdAt);
        return map;
    }

    /**
     * Deserializes a Home from a stored map representation.
     *
     * @param ownerUuid Owning player UUID
     * @param map       Map containing stored data
     * @return Deserialized Home or null if data is corrupt
     */
    public static Home deserialize(UUID ownerUuid, Map<String, Object> map) {
        if (ownerUuid == null || map == null) {
            return null;
        }

        try {
            String name = String.valueOf(map.get("name"));
            String worldUuidStr = String.valueOf(map.get("worldUuid"));
            UUID worldUuid = ValidationUtils.parseUUID(worldUuidStr);
            if (worldUuid == null) {
                return null;
            }

            String worldName = map.containsKey("worldName") ? String.valueOf(map.get("worldName")) : "unknown";
            double x = ((Number) map.get("x")).doubleValue();
            double y = ((Number) map.get("y")).doubleValue();
            double z = ((Number) map.get("z")).doubleValue();
            float yaw = map.containsKey("yaw") ? ((Number) map.get("yaw")).floatValue() : 0.0f;
            float pitch = map.containsKey("pitch") ? ((Number) map.get("pitch")).floatValue() : 0.0f;
            long createdAt = map.containsKey("createdAt") ? ((Number) map.get("createdAt")).longValue() : System.currentTimeMillis();

            if (!ValidationUtils.isValidCoordinates(x, y, z)) {
                return null;
            }

            return new Home(ownerUuid, name, worldUuid, worldName, x, y, z, yaw, pitch, createdAt);
        } catch (Exception e) {
            return null;
        }
    }
}
