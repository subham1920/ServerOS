package net.serveros.modules.warps.model;

import net.serveros.core.util.ValidationUtils;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable domain record representing a public, restricted, or administrative warp location.
 *
 * @param warpId           Unique immutable warp UUID
 * @param creatorUuid      UUID of the creator
 * @param creatorName      Username of the creator
 * @param name             Display name (case-preserved)
 * @param description      Description text (MiniMessage or plain text)
 * @param icon             Material icon used for GUI rendering
 * @param worldUuid        Authoritative UUID of the world
 * @param worldName        Informational display name of the world
 * @param x                X coordinate
 * @param y                Y coordinate
 * @param z                Z coordinate
 * @param yaw              Yaw angle
 * @param pitch            Pitch angle
 * @param createdAt        Creation epoch millisecond timestamp
 * @param lastModified     Last modified epoch millisecond timestamp
 * @param accessType       Access mode (PUBLIC, PERMISSION_RESTRICTED, ADMIN_ONLY)
 * @param customPermission Custom permission node (optional, for PERMISSION_RESTRICTED)
 */
public record Warp(
        UUID warpId,
        UUID creatorUuid,
        String creatorName,
        String name,
        String description,
        Material icon,
        UUID worldUuid,
        String worldName,
        double x,
        double y,
        double z,
        float yaw,
        float pitch,
        long createdAt,
        long lastModified,
        WarpAccessType accessType,
        String customPermission
) {
    public Warp {
        Objects.requireNonNull(warpId, "warpId cannot be null");
        Objects.requireNonNull(creatorUuid, "creatorUuid cannot be null");
        creatorName = (creatorName == null || creatorName.isBlank()) ? "Console" : creatorName;
        Objects.requireNonNull(name, "name cannot be null");
        description = (description == null) ? "" : description;
        icon = (icon == null) ? Material.ENDER_PEARL : icon;
        Objects.requireNonNull(worldUuid, "worldUuid cannot be null");
        worldName = (worldName == null || worldName.isBlank()) ? "unknown" : worldName;
        accessType = (accessType == null) ? WarpAccessType.PUBLIC : accessType;
    }

    /**
     * Factory creating a Warp from a Bukkit Location.
     */
    public static Warp create(UUID creatorUuid, String creatorName, String name, String description, Material icon, Location location, WarpAccessType accessType, String customPermission) {
        Objects.requireNonNull(location, "location cannot be null");
        World world = Objects.requireNonNull(location.getWorld(), "world cannot be null");
        long now = System.currentTimeMillis();

        return new Warp(
                UUID.randomUUID(),
                creatorUuid,
                creatorName,
                name.trim(),
                description,
                icon != null ? icon : Material.ENDER_PEARL,
                world.getUID(),
                world.getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch(),
                now,
                now,
                accessType != null ? accessType : WarpAccessType.PUBLIC,
                customPermission
        );
    }

    /**
     * Normalized name for case-insensitive lookup and duplicate detection.
     */
    public String getNormalizedName() {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /**
     * Creates a new Warp with updated coordinate position.
     */
    public Warp withLocation(Location location) {
        Objects.requireNonNull(location, "location cannot be null");
        World world = Objects.requireNonNull(location.getWorld(), "world cannot be null");

        return new Warp(
                warpId,
                creatorUuid,
                creatorName,
                name,
                description,
                icon,
                world.getUID(),
                world.getName(),
                location.getX(),
                location.getY(),
                location.getZ(),
                location.getYaw(),
                location.getPitch(),
                createdAt,
                System.currentTimeMillis(),
                accessType,
                customPermission
        );
    }

    /**
     * Creates a new Warp with updated metadata (icon, description, accessType, permission).
     */
    public Warp withMetadata(String description, Material icon, WarpAccessType accessType, String customPermission) {
        return new Warp(
                warpId,
                creatorUuid,
                creatorName,
                name,
                description != null ? description : this.description,
                icon != null ? icon : this.icon,
                worldUuid,
                worldName,
                x,
                y,
                z,
                yaw,
                pitch,
                createdAt,
                System.currentTimeMillis(),
                accessType != null ? accessType : this.accessType,
                customPermission
        );
    }

    /**
     * Serializes this Warp to a persistent Map.
     */
    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("warpId", warpId.toString());
        map.put("creatorUuid", creatorUuid.toString());
        map.put("creatorName", creatorName);
        map.put("name", name);
        map.put("description", description);
        map.put("icon", icon.name());
        map.put("worldUuid", worldUuid.toString());
        map.put("worldName", worldName);
        map.put("x", x);
        map.put("y", y);
        map.put("z", z);
        map.put("yaw", (double) yaw);
        map.put("pitch", (double) pitch);
        map.put("createdAt", createdAt);
        map.put("lastModified", lastModified);
        map.put("accessType", accessType.name());
        if (customPermission != null && !customPermission.isBlank()) {
            map.put("customPermission", customPermission);
        }
        return map;
    }

    /**
     * Deserializes a Warp from a persistent Map.
     */
    public static Warp deserialize(Map<String, Object> map) {
        if (map == null) return null;

        try {
            String warpIdStr = String.valueOf(map.get("warpId"));
            UUID warpId = ValidationUtils.parseUUID(warpIdStr);
            if (warpId == null) warpId = UUID.randomUUID();

            String creatorUuidStr = String.valueOf(map.get("creatorUuid"));
            UUID creatorUuid = ValidationUtils.parseUUID(creatorUuidStr);
            if (creatorUuid == null) creatorUuid = new UUID(0L, 0L);

            String creatorName = map.containsKey("creatorName") ? String.valueOf(map.get("creatorName")) : "Console";
            String name = String.valueOf(map.get("name"));
            String description = map.containsKey("description") ? String.valueOf(map.get("description")) : "";

            Material icon = Material.ENDER_PEARL;
            if (map.containsKey("icon")) {
                try {
                    icon = Material.valueOf(String.valueOf(map.get("icon")).toUpperCase(Locale.ROOT));
                } catch (Exception ignored) {
                }
            }

            String worldUuidStr = String.valueOf(map.get("worldUuid"));
            UUID worldUuid = ValidationUtils.parseUUID(worldUuidStr);
            if (worldUuid == null) return null;

            String worldName = map.containsKey("worldName") ? String.valueOf(map.get("worldName")) : "unknown";
            double x = ((Number) map.get("x")).doubleValue();
            double y = ((Number) map.get("y")).doubleValue();
            double z = ((Number) map.get("z")).doubleValue();
            float yaw = map.containsKey("yaw") ? ((Number) map.get("yaw")).floatValue() : 0.0f;
            float pitch = map.containsKey("pitch") ? ((Number) map.get("pitch")).floatValue() : 0.0f;

            long createdAt = map.containsKey("createdAt") ? ((Number) map.get("createdAt")).longValue() : System.currentTimeMillis();
            long lastModified = map.containsKey("lastModified") ? ((Number) map.get("lastModified")).longValue() : createdAt;

            WarpAccessType accessType = WarpAccessType.PUBLIC;
            if (map.containsKey("accessType")) {
                try {
                    accessType = WarpAccessType.valueOf(String.valueOf(map.get("accessType")).toUpperCase(Locale.ROOT));
                } catch (Exception ignored) {
                }
            }

            String customPermission = map.containsKey("customPermission") ? String.valueOf(map.get("customPermission")) : null;

            if (!ValidationUtils.isValidCoordinates(x, y, z)) {
                return null;
            }

            return new Warp(
                    warpId,
                    creatorUuid,
                    creatorName,
                    name,
                    description,
                    icon,
                    worldUuid,
                    worldName,
                    x,
                    y,
                    z,
                    yaw,
                    pitch,
                    createdAt,
                    lastModified,
                    accessType,
                    customPermission
            );
        } catch (Exception e) {
            return null;
        }
    }
}
