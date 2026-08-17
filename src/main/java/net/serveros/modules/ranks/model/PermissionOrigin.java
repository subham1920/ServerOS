package net.serveros.modules.ranks.model;

/**
 * Origin source describing where an effective permission was resolved from.
 */
public enum PermissionOrigin {

    DIRECT_USER("Direct User Override"),
    PRIMARY_RANK("Primary Rank"),
    INHERITED_RANK("Inherited Parent Rank"),
    WILDCARD("Wildcard Match"),
    DEFAULT_RANK("Default Rank"),
    BUKKIT_DEFAULT("Server / OP Default"),
    LUCKPERMS("LuckPerms Provider");

    private final String displayName;

    PermissionOrigin(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
