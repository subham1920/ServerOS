package net.serveros.modules.scoreboard.model;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Domain record managing individual player scoreboard toggle preferences.
 */
public record ScoreboardPreference(
        UUID playerUuid,
        boolean scoreboardEnabled
) {
    public ScoreboardPreference {
        Objects.requireNonNull(playerUuid, "playerUuid cannot be null");
    }

    public static ScoreboardPreference defaults(UUID playerUuid) {
        return new ScoreboardPreference(playerUuid, true);
    }

    public Map<String, Object> serialize() {
        return Map.of(
                "playerUuid", playerUuid.toString(),
                "scoreboardEnabled", scoreboardEnabled
        );
    }

    public static ScoreboardPreference deserialize(Map<String, Object> map) {
        if (map == null || map.isEmpty()) {
            throw new IllegalArgumentException("Serialized map cannot be null or empty");
        }
        UUID uuid = UUID.fromString((String) map.get("playerUuid"));
        boolean enabled = map.get("scoreboardEnabled") instanceof Boolean b ? b : true;
        return new ScoreboardPreference(uuid, enabled);
    }
}
