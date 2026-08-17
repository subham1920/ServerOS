package net.serveros.modules.staff.model;

/**
 * Lifecycle states of Staff Mode for an administrator.
 */
public enum StaffModeState {

    /**
     * Staff mode is completely inactive; player is in standard survival/gameplay mode.
     */
    DISABLED,

    /**
     * Staff mode is currently saving survival state and awaiting storage persistence before equipping tools.
     */
    ENABLING,

    /**
     * Staff mode is fully active with staff tools equipped, godmode, and flight active.
     */
    ENABLED,

    /**
     * Staff mode is currently cleaning up tools and restoring survival inventory/state.
     */
    DISABLING,

    /**
     * Staff mode is recovering an interrupted or crashed session on player connect.
     */
    RECOVERING
}
