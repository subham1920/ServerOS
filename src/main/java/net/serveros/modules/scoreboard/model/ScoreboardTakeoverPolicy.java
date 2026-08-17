package net.serveros.modules.scoreboard.model;

/**
 * Policy defining behavior when an external plugin alters a player's active Scoreboard.
 */
public enum ScoreboardTakeoverPolicy {
    YIELD("Yield", "Yields control to the external plugin until next world change or toggle."),
    RECLAIM("Reclaim", "Reclaims ownership and re-applies the ServerOS scoreboard."),
    IGNORE("Ignore", "Continues background rendering without forcing player assignment.");

    private final String displayName;
    private final String description;

    ScoreboardTakeoverPolicy(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public static ScoreboardTakeoverPolicy fromString(String name, ScoreboardTakeoverPolicy def) {
        if (name == null || name.isBlank()) return def;
        for (ScoreboardTakeoverPolicy policy : values()) {
            if (policy.name().equalsIgnoreCase(name) || policy.name().replace("_", "").equalsIgnoreCase(name.replace("-", "").replace("_", ""))) {
                return policy;
            }
        }
        return def;
    }
}
