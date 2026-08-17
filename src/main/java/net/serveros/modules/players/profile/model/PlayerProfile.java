package net.serveros.modules.players.profile.model;

import net.serveros.core.util.ValidationUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable domain record representing a player's persistent administrative profile.
 *
 * @param uuid           Player authoritative UUID
 * @param username       Last known username
 * @param lastIp         Last known IP address (isolated for authorized staff)
 * @param firstSeen      Epoch millisecond of first join
 * @param lastSeen       Epoch millisecond of last join or logout
 * @param playTimeMillis Total accumulated playtime in milliseconds
 * @param godMode        Whether invulnerability mode is persistent
 * @param flyMode        Whether flight mode is persistent
 */
public record PlayerProfile(
        UUID uuid,
        String username,
        String lastIp,
        long firstSeen,
        long lastSeen,
        long playTimeMillis,
        boolean godMode,
        boolean flyMode
) {
    public PlayerProfile {
        Objects.requireNonNull(uuid, "uuid cannot be null");
        username = (username == null || username.isBlank()) ? "Unknown" : username;
        lastIp = (lastIp == null || lastIp.isBlank()) ? "0.0.0.0" : lastIp;
    }

    public static PlayerProfile createNew(UUID uuid, String username, String ip) {
        long now = System.currentTimeMillis();
        return new PlayerProfile(uuid, username, ip, now, now, 0L, false, false);
    }

    public PlayerProfile withPlaytime(long additionalMillis) {
        return new PlayerProfile(uuid, username, lastIp, firstSeen, System.currentTimeMillis(), playTimeMillis + Math.max(0L, additionalMillis), godMode, flyMode);
    }

    public PlayerProfile withFlags(boolean newGodMode, boolean newFlyMode) {
        return new PlayerProfile(uuid, username, lastIp, firstSeen, lastSeen, playTimeMillis, newGodMode, newFlyMode);
    }

    public PlayerProfile withSeen(String newUsername, String newIp) {
        return new PlayerProfile(uuid, newUsername != null ? newUsername : username, newIp != null ? newIp : lastIp, firstSeen, System.currentTimeMillis(), playTimeMillis, godMode, flyMode);
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("uuid", uuid.toString());
        map.put("username", username);
        map.put("lastIp", lastIp);
        map.put("firstSeen", firstSeen);
        map.put("lastSeen", lastSeen);
        map.put("playTimeMillis", playTimeMillis);
        map.put("godMode", godMode);
        map.put("flyMode", flyMode);
        return map;
    }

    public static PlayerProfile deserialize(Map<String, Object> map) {
        if (map == null) return null;

        try {
            String uuidStr = String.valueOf(map.get("uuid"));
            UUID uuid = ValidationUtils.parseUUID(uuidStr);
            if (uuid == null) return null;

            String username = map.containsKey("username") ? String.valueOf(map.get("username")) : "Unknown";
            String lastIp = map.containsKey("lastIp") ? String.valueOf(map.get("lastIp")) : "0.0.0.0";
            long firstSeen = map.containsKey("firstSeen") ? ((Number) map.get("firstSeen")).longValue() : System.currentTimeMillis();
            long lastSeen = map.containsKey("lastSeen") ? ((Number) map.get("lastSeen")).longValue() : firstSeen;
            long playTimeMillis = map.containsKey("playTimeMillis") ? ((Number) map.get("playTimeMillis")).longValue() : 0L;
            boolean godMode = map.containsKey("godMode") && Boolean.parseBoolean(String.valueOf(map.get("godMode")));
            boolean flyMode = map.containsKey("flyMode") && Boolean.parseBoolean(String.valueOf(map.get("flyMode")));

            return new PlayerProfile(uuid, username, lastIp, firstSeen, lastSeen, playTimeMillis, godMode, flyMode);
        } catch (Exception e) {
            return null;
        }
    }
}
