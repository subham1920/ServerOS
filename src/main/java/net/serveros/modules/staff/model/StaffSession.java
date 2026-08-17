package net.serveros.modules.staff.model;

import net.serveros.core.util.ValidationUtils;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;

import java.util.*;

/**
 * Immutable domain record representing an active or saved Staff Mode session snapshot.
 * Captures all player survival state, inventory bytes, vitals, and metadata.
 */
public record StaffSession(
        UUID playerUuid,
        UUID sessionUuid,
        int snapshotVersion,
        long createdTimestamp,
        String pluginVersion,
        StaffModeState state,
        byte[] mainInventoryBytes,
        byte[] armorBytes,
        byte[] offhandBytes,
        GameMode previousGameMode,
        UUID previousWorldUuid,
        String previousWorldName,
        double previousX,
        double previousY,
        double previousZ,
        float previousYaw,
        float previousPitch,
        double savedHealth,
        int savedFoodLevel,
        float savedSaturation,
        float savedExp,
        int savedLevel,
        boolean allowFlight,
        boolean flying,
        int fireTicks,
        float fallDistance,
        boolean vanished,
        boolean staffChatActive,
        UUID spectatingTargetUuid
) {

    public StaffSession {
        Objects.requireNonNull(playerUuid, "playerUuid cannot be null");
        Objects.requireNonNull(sessionUuid, "sessionUuid cannot be null");
        Objects.requireNonNull(state, "state cannot be null");
        mainInventoryBytes = mainInventoryBytes != null ? mainInventoryBytes : new byte[0];
        armorBytes = armorBytes != null ? armorBytes : new byte[0];
        offhandBytes = offhandBytes != null ? offhandBytes : new byte[0];
        previousGameMode = previousGameMode != null ? previousGameMode : GameMode.SURVIVAL;
    }

    public ItemStack[] getMainItems() {
        if (mainInventoryBytes == null || mainInventoryBytes.length == 0) {
            return new ItemStack[36];
        }
        try {
            return ItemStack.deserializeItemsFromBytes(mainInventoryBytes);
        } catch (Throwable e) {
            return new ItemStack[36];
        }
    }

    public ItemStack[] getArmorItems() {
        if (armorBytes == null || armorBytes.length == 0) {
            return new ItemStack[4];
        }
        try {
            return ItemStack.deserializeItemsFromBytes(armorBytes);
        } catch (Throwable e) {
            return new ItemStack[4];
        }
    }

    public ItemStack getOffhandItem() {
        if (offhandBytes == null || offhandBytes.length == 0) {
            return null;
        }
        try {
            return ItemStack.deserializeBytes(offhandBytes);
        } catch (Throwable e) {
            return null;
        }
    }

    public Location getPreviousLocation() {
        if (previousWorldUuid == null) return null;
        World world = Bukkit.getWorld(previousWorldUuid);
        if (world == null && previousWorldName != null) {
            world = Bukkit.getWorld(previousWorldName);
        }
        if (world == null) return null;
        return new Location(world, previousX, previousY, previousZ, previousYaw, previousPitch);
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("playerUuid", playerUuid.toString());
        map.put("sessionUuid", sessionUuid.toString());
        map.put("snapshotVersion", snapshotVersion);
        map.put("createdTimestamp", createdTimestamp);
        map.put("pluginVersion", pluginVersion != null ? pluginVersion : "1.0.0");
        map.put("state", state.name());

        map.put("mainInventoryBytes", Base64.getEncoder().encodeToString(mainInventoryBytes));
        map.put("armorBytes", Base64.getEncoder().encodeToString(armorBytes));
        map.put("offhandBytes", Base64.getEncoder().encodeToString(offhandBytes));

        map.put("previousGameMode", previousGameMode.name());
        map.put("previousWorldUuid", previousWorldUuid != null ? previousWorldUuid.toString() : null);
        map.put("previousWorldName", previousWorldName);
        map.put("previousX", previousX);
        map.put("previousY", previousY);
        map.put("previousZ", previousZ);
        map.put("previousYaw", (double) previousYaw);
        map.put("previousPitch", (double) previousPitch);

        map.put("savedHealth", savedHealth);
        map.put("savedFoodLevel", savedFoodLevel);
        map.put("savedSaturation", (double) savedSaturation);
        map.put("savedExp", (double) savedExp);
        map.put("savedLevel", savedLevel);
        map.put("allowFlight", allowFlight);
        map.put("flying", flying);
        map.put("fireTicks", fireTicks);
        map.put("fallDistance", (double) fallDistance);
        map.put("vanished", vanished);
        map.put("staffChatActive", staffChatActive);
        map.put("spectatingTargetUuid", spectatingTargetUuid != null ? spectatingTargetUuid.toString() : null);

        return map;
    }

    public static StaffSession deserialize(Map<String, Object> map) {
        if (map == null) return null;

        UUID playerUuid = ValidationUtils.parseUUID((String) map.get("playerUuid"));
        UUID sessionUuid = ValidationUtils.parseUUID((String) map.get("sessionUuid"));
        if (playerUuid == null) return null;
        if (sessionUuid == null) sessionUuid = UUID.randomUUID();

        int snapshotVersion = map.get("snapshotVersion") instanceof Number n ? n.intValue() : 1;
        long createdTimestamp = map.get("createdTimestamp") instanceof Number n ? n.longValue() : System.currentTimeMillis();
        String pluginVersion = (String) map.getOrDefault("pluginVersion", "1.0.0");

        StaffModeState state;
        try {
            state = StaffModeState.valueOf((String) map.getOrDefault("state", "ENABLED"));
        } catch (IllegalArgumentException e) {
            state = StaffModeState.ENABLED;
        }

        byte[] mainBytes = decodeBase64((String) map.get("mainInventoryBytes"));
        byte[] armorBytes = decodeBase64((String) map.get("armorBytes"));
        byte[] offhandBytes = decodeBase64((String) map.get("offhandBytes"));

        GameMode gameMode;
        try {
            gameMode = GameMode.valueOf((String) map.getOrDefault("previousGameMode", "SURVIVAL"));
        } catch (IllegalArgumentException e) {
            gameMode = GameMode.SURVIVAL;
        }

        UUID worldUuid = ValidationUtils.parseUUID((String) map.get("previousWorldUuid"));
        String worldName = (String) map.get("previousWorldName");
        double x = map.get("previousX") instanceof Number n ? n.doubleValue() : 0.0;
        double y = map.get("previousY") instanceof Number n ? n.doubleValue() : 64.0;
        double z = map.get("previousZ") instanceof Number n ? n.doubleValue() : 0.0;
        float yaw = map.get("previousYaw") instanceof Number n ? n.floatValue() : 0.0f;
        float pitch = map.get("previousPitch") instanceof Number n ? n.floatValue() : 0.0f;

        double health = map.get("savedHealth") instanceof Number n ? n.doubleValue() : 20.0;
        int food = map.get("savedFoodLevel") instanceof Number n ? n.intValue() : 20;
        float sat = map.get("savedSaturation") instanceof Number n ? n.floatValue() : 20.0f;
        float exp = map.get("savedExp") instanceof Number n ? n.floatValue() : 0.0f;
        int level = map.get("savedLevel") instanceof Number n ? n.intValue() : 0;
        boolean allowFlight = Boolean.TRUE.equals(map.get("allowFlight"));
        boolean flying = Boolean.TRUE.equals(map.get("flying"));
        int fireTicks = map.get("fireTicks") instanceof Number n ? n.intValue() : 0;
        float fallDistance = map.get("fallDistance") instanceof Number n ? n.floatValue() : 0.0f;
        boolean vanished = Boolean.TRUE.equals(map.get("vanished"));
        boolean staffChatActive = Boolean.TRUE.equals(map.get("staffChatActive"));
        UUID spectatingTargetUuid = ValidationUtils.parseUUID((String) map.get("spectatingTargetUuid"));

        return new StaffSession(
                playerUuid,
                sessionUuid,
                snapshotVersion,
                createdTimestamp,
                pluginVersion,
                state,
                mainBytes,
                armorBytes,
                offhandBytes,
                gameMode,
                worldUuid,
                worldName,
                x,
                y,
                z,
                yaw,
                pitch,
                health,
                food,
                sat,
                exp,
                level,
                allowFlight,
                flying,
                fireTicks,
                fallDistance,
                vanished,
                staffChatActive,
                spectatingTargetUuid
        );
    }

    private static byte[] decodeBase64(String encoded) {
        if (encoded == null || encoded.isBlank()) {
            return new byte[0];
        }
        try {
            return Base64.getDecoder().decode(encoded);
        } catch (IllegalArgumentException e) {
            return new byte[0];
        }
    }
}
