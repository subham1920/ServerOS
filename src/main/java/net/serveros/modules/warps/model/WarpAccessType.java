package net.serveros.modules.warps.model;

/**
 * Access and visibility mode for a warp.
 */
public enum WarpAccessType {
    /**
     * Accessible to all players with the base warp permission.
     */
    PUBLIC,

    /**
     * Accessible only to players possessing a specific permission node.
     */
    PERMISSION_RESTRICTED,

    /**
     * Accessible only to server administrators.
     */
    ADMIN_ONLY;

    public String getDisplayName() {
        return switch (this) {
            case PUBLIC -> "<green>Public</green>";
            case PERMISSION_RESTRICTED -> "<gold>Permission Restricted</gold>";
            case ADMIN_ONLY -> "<red>Admin Only</red>";
        };
    }
}
