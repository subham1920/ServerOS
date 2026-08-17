package net.serveros.modules.spawn.model;

import net.serveros.core.util.ValidationUtils;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable representation of a ServerOS-managed spawn point.
 */
public record SpawnPoint(
        String id,
        SpawnType type,
        UUID worldUuid,
        String worldName,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        UUID creatorUuid,
        String creatorName,
        long createdAt,
        long lastModified,
        int priority,
        String groupRankId
) {

    public SpawnPoint {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        Objects.requireNonNull(worldUuid, "worldUuid cannot be null");
        Objects.requireNonNull(worldName, "worldName cannot be null");
        if (creatorName == null) creatorName = "Console";
        if (groupRankId == null) groupRankId = "";
    }

    /**
     * Constructs a {@link SpawnPoint} from an existing Bukkit {@link Location}.
     */
    public static SpawnPoint fromLocation(
            String id,
            SpawnType type,
            Location location,
            UUID creatorUuid,
            String creatorName,
            int priority,
            String groupRankId
    ) {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        Objects.requireNonNull(location, "location cannot be null");
        World world = Objects.requireNonNull(location.getWorld(), "location world cannot be null");

        long now = System.currentTimeMillis();
        return new SpawnPoint(
                id,
                type,
                world.getUID(),
                world.getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch(),
                creatorUuid != null ? creatorUuid : new UUID(0L, 0L),
                creatorName != null ? creatorName : "Console",
                now,
                now,
                priority,
                groupRankId != null ? groupRankId : ""
        );
    }

    /**
     * Resolves this spawn point to a Bukkit {@link Location} if the world is currently loaded.
     *
     * @param server Bukkit server instance
     * @return Bukkit Location, or null if the world is not loaded
     */
    public Location toLocation(Server server) {
        if (server == null) {
            return null;
        }
        World world = server.getWorld(worldUuid);
        if (world == null) {
            return null;
        }
        return new Location(world, x, y, z, yaw, pitch);
    }

    /**
     * Serializes this spawn point to a Map for StorageService persistence.
     */
    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("type", type.name());
        map.put("world-uuid", worldUuid.toString());
        map.put("world-name", worldName);
        map.put("x", x);
        map.put("y", y);
        map.put("z", z);
        map.put("yaw", (double) yaw);
        map.put("pitch", (double) pitch);
        map.put("creator-uuid", creatorUuid.toString());
        map.put("creator-name", creatorName);
        map.put("created-at", createdAt);
        map.put("last-modified", lastModified);
        map.put("priority", priority);
        map.put("group-rank-id", groupRankId);
        return map;
    }

    /**
     * Deserializes a Map into a {@link SpawnPoint}.
     */
    public static SpawnPoint deserialize(String id, Map<String, Object> map) {
        if (map == null) {
            return null;
        }

        try {
            String spawnId = map.containsKey("id") ? String.valueOf(map.get("id")) : id;
            if (spawnId == null || spawnId.isBlank()) {
                spawnId = id;
            }

            SpawnType type = SpawnType.GLOBAL;
            if (map.containsKey("type")) {
                try {
                    type = SpawnType.valueOf(String.valueOf(map.get("type")));
                } catch (Exception ignored) {
                }
            }

            UUID worldUuid = ValidationUtils.parseUUID(String.valueOf(map.get("world-uuid")));
            if (worldUuid == null) {
                return null;
            }

            String worldName = map.containsKey("world-name") ? String.valueOf(map.get("world-name")) : "world";
            double x = ((Number) map.get("x")).doubleValue();
            double y = ((Number) map.get("y")).doubleValue();
            double z = ((Number) map.get("z")).doubleValue();

            if (!ValidationUtils.isValidCoordinates(x, y, z)) {
                return null;
            }

            float yaw = map.containsKey("yaw") ? ((Number) map.get("yaw")).floatValue() : 0.0f;
            float pitch = map.containsKey("pitch") ? ((Number) map.get("pitch")).floatValue() : 0.0f;

            UUID creatorUuid = map.containsKey("creator-uuid")
                    ? ValidationUtils.parseUUID(String.valueOf(map.get("creator-uuid")))
                    : new UUID(0L, 0L);
            if (creatorUuid == null) {
                creatorUuid = new UUID(0L, 0L);
            }

            String creatorName = map.containsKey("creator-name") ? String.valueOf(map.get("creator-name")) : "Console";
            long createdAt = map.containsKey("created-at") ? ((Number) map.get("created-at")).longValue() : System.currentTimeMillis();
            long lastModified = map.containsKey("last-modified") ? ((Number) map.get("last-modified")).longValue() : createdAt;
            int priority = map.containsKey("priority") ? ((Number) map.get("priority")).intValue() : 0;
            String groupRankId = map.containsKey("group-rank-id") ? String.valueOf(map.get("group-rank-id")) : "";

            return new SpawnPoint(
                    spawnId,
                    type,
                    worldUuid,
                    worldName,
                    x,
                    y,
                    z,
                    yaw,
                    pitch,
                    creatorUuid,
                    creatorName,
                    createdAt,
                    lastModified,
                    priority,
                    groupRankId
            );
        } catch (Exception e) {
            return null;
        }
    }
}
