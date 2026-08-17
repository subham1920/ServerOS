package net.serveros.modules.scoreboard.model;

import java.util.List;
import java.util.Objects;

/**
 * Immutable domain record representing a configured scoreboard layout template.
 */
public record ScoreboardTemplate(
        String id,
        String displayName,
        List<String> titleFrames,
        List<String> lines,
        boolean enabled,
        int updateIntervalTicks,
        int titleAnimationIntervalTicks,
        List<String> worldRestrictions,
        String requiredPermission,
        int priority
) {
    public ScoreboardTemplate {
        Objects.requireNonNull(id, "id cannot be null");
        displayName = displayName != null ? displayName : id;
        titleFrames = (titleFrames != null && !titleFrames.isEmpty()) ? List.copyOf(titleFrames) : List.of("<bold>ServerOS</bold>");
        lines = lines != null ? List.copyOf(lines) : List.of();
        updateIntervalTicks = Math.max(1, updateIntervalTicks);
        titleAnimationIntervalTicks = Math.max(1, titleAnimationIntervalTicks);
        worldRestrictions = worldRestrictions != null ? List.copyOf(worldRestrictions) : List.of();
        requiredPermission = requiredPermission != null ? requiredPermission : "";
    }
}
