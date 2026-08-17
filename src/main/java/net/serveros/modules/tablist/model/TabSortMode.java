package net.serveros.modules.tablist.model;

/**
 * Supported player list sorting modes for the tablist.
 */
public enum TabSortMode {
    RANK_DESCENDING("Rank (Highest First)", "Sorts players by rank weight descending, with name as tie-breaker."),
    RANK_ASCENDING("Rank (Lowest First)", "Sorts players by rank weight ascending, with name as tie-breaker."),
    ALPHABETICAL("Alphabetical (A-Z)", "Sorts players purely alphabetically by player username."),
    STAFF_FIRST("Staff First", "Pins active staff members to the top, then sorts by rank weight descending.");

    private final String displayName;
    private final String description;

    TabSortMode(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public TabSortMode next() {
        TabSortMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }

    public static TabSortMode fromString(String name, TabSortMode def) {
        if (name == null || name.isBlank()) return def;
        for (TabSortMode mode : values()) {
            if (mode.name().equalsIgnoreCase(name) || mode.name().replace("_", "").equalsIgnoreCase(name.replace("-", "").replace("_", ""))) {
                return mode;
            }
        }
        return def;
    }
}
