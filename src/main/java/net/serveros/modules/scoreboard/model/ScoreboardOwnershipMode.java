package net.serveros.modules.scoreboard.model;

/**
 * Scoreboard ownership operational mode.
 */
public enum ScoreboardOwnershipMode {
    SERVEROS("ServerOS Dedicated", "ServerOS manages private per-player scoreboards."),
    DISABLED("Disabled", "Scoreboard module is disabled.");

    private final String displayName;
    private final String description;

    ScoreboardOwnershipMode(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public static ScoreboardOwnershipMode fromString(String name, ScoreboardOwnershipMode def) {
        if (name == null || name.isBlank()) return def;
        for (ScoreboardOwnershipMode mode : values()) {
            if (mode.name().equalsIgnoreCase(name) || mode.name().replace("_", "").equalsIgnoreCase(name.replace("-", "").replace("_", ""))) {
                return mode;
            }
        }
        return def;
    }
}
