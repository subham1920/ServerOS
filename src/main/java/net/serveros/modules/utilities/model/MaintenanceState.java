package net.serveros.modules.utilities.model;

import java.util.Map;
import java.util.UUID;

/**
 * Immutable domain model representing server maintenance state.
 */
public record MaintenanceState(
        boolean enabled,
        String reason,
        UUID actorUuid,
        String actorName,
        long enabledAt,
        int schemaVersion
) {

    public static final int CURRENT_SCHEMA_VERSION = 1;

    public static MaintenanceState disabled() {
        return new MaintenanceState(false, "Scheduled system maintenance", null, "Console", 0L, CURRENT_SCHEMA_VERSION);
    }

    public static MaintenanceState of(boolean enabled, String reason, UUID actorUuid, String actorName) {
        return new MaintenanceState(
                enabled,
                (reason != null && !reason.isBlank()) ? reason : "Scheduled system maintenance",
                actorUuid,
                (actorName != null && !actorName.isBlank()) ? actorName : "Console",
                enabled ? System.currentTimeMillis() : 0L,
                CURRENT_SCHEMA_VERSION
        );
    }

    public Map<String, Object> serialize() {
        return Map.of(
                "enabled", enabled,
                "reason", reason,
                "actorUuid", actorUuid != null ? actorUuid.toString() : "",
                "actorName", actorName != null ? actorName : "Console",
                "enabledAt", enabledAt,
                "schemaVersion", schemaVersion
        );
    }

    public static MaintenanceState deserialize(Map<String, Object> map) {
        if (map == null || map.isEmpty()) {
            return disabled();
        }

        boolean enabled = Boolean.parseBoolean(String.valueOf(map.getOrDefault("enabled", "false")));
        String reason = String.valueOf(map.getOrDefault("reason", "Scheduled system maintenance"));
        String actorUuidStr = String.valueOf(map.getOrDefault("actorUuid", ""));
        UUID actorUuid = (!actorUuidStr.isBlank()) ? UUID.fromString(actorUuidStr) : null;
        String actorName = String.valueOf(map.getOrDefault("actorName", "Console"));
        long enabledAt = Long.parseLong(String.valueOf(map.getOrDefault("enabledAt", "0")));
        int schemaVersion = Integer.parseInt(String.valueOf(map.getOrDefault("schemaVersion", "1")));

        return new MaintenanceState(enabled, reason, actorUuid, actorName, enabledAt, schemaVersion);
    }
}
