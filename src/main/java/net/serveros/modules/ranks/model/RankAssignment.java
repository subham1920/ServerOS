package net.serveros.modules.ranks.model;

import net.serveros.core.util.ValidationUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain record representing an assigned rank on a player.
 */
public record RankAssignment(
        UUID playerUuid,
        String rankId,
        long assignedTimestamp,
        long expirationTimestamp,
        String actorUuid,
        String actorName
) {

    public RankAssignment {
        Objects.requireNonNull(playerUuid, "playerUuid cannot be null");
        Objects.requireNonNull(rankId, "rankId cannot be null");
        rankId = rankId.toLowerCase().trim();
        actorUuid = actorUuid != null ? actorUuid : "CONSOLE";
        actorName = actorName != null ? actorName : "Console";
    }

    public boolean isPermanent() {
        return expirationTimestamp <= 0;
    }

    public boolean isExpired() {
        return !isPermanent() && System.currentTimeMillis() >= expirationTimestamp;
    }

    public long getRemainingMillis() {
        if (isPermanent()) return -1;
        return Math.max(0, expirationTimestamp - System.currentTimeMillis());
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("playerUuid", playerUuid.toString());
        map.put("rankId", rankId);
        map.put("assignedTimestamp", assignedTimestamp);
        map.put("expirationTimestamp", expirationTimestamp);
        map.put("actorUuid", actorUuid);
        map.put("actorName", actorName);
        return map;
    }

    public static RankAssignment deserialize(Map<String, Object> map) {
        if (map == null) return null;

        UUID playerUuid = ValidationUtils.parseUUID((String) map.get("playerUuid"));
        String rankId = (String) map.get("rankId");
        if (playerUuid == null || rankId == null) return null;

        long assigned = map.get("assignedTimestamp") instanceof Number n ? n.longValue() : System.currentTimeMillis();
        long expiration = map.get("expirationTimestamp") instanceof Number n ? n.longValue() : 0L;
        String actorUuid = (String) map.getOrDefault("actorUuid", "CONSOLE");
        String actorName = (String) map.getOrDefault("actorName", "Console");

        return new RankAssignment(playerUuid, rankId, assigned, expiration, actorUuid, actorName);
    }
}
