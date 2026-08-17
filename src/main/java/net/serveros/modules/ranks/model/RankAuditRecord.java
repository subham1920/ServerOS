package net.serveros.modules.ranks.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain record representing an audit log entry for rank or permission modifications.
 */
public record RankAuditRecord(
        UUID id,
        String actorUuid,
        String actorName,
        String targetId,
        String action,
        String oldValue,
        String newValue,
        long timestamp
) {

    public RankAuditRecord {
        id = id != null ? id : UUID.randomUUID();
        actorUuid = actorUuid != null ? actorUuid : "CONSOLE";
        actorName = actorName != null ? actorName : "Console";
        Objects.requireNonNull(targetId, "targetId cannot be null");
        Objects.requireNonNull(action, "action cannot be null");
        oldValue = oldValue != null ? oldValue : "none";
        newValue = newValue != null ? newValue : "none";
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id.toString());
        map.put("actorUuid", actorUuid);
        map.put("actorName", actorName);
        map.put("targetId", targetId);
        map.put("action", action);
        map.put("oldValue", oldValue);
        map.put("newValue", newValue);
        map.put("timestamp", timestamp);
        return map;
    }

    public static RankAuditRecord deserialize(Map<String, Object> map) {
        if (map == null) return null;

        UUID id = map.containsKey("id") ? UUID.fromString((String) map.get("id")) : UUID.randomUUID();
        String actorUuid = (String) map.getOrDefault("actorUuid", "CONSOLE");
        String actorName = (String) map.getOrDefault("actorName", "Console");
        String targetId = (String) map.get("targetId");
        String action = (String) map.get("action");
        String oldValue = (String) map.getOrDefault("oldValue", "none");
        String newValue = (String) map.getOrDefault("newValue", "none");
        long timestamp = map.get("timestamp") instanceof Number n ? n.longValue() : System.currentTimeMillis();

        if (targetId == null || action == null) return null;
        return new RankAuditRecord(id, actorUuid, actorName, targetId, action, oldValue, newValue, timestamp);
    }
}
