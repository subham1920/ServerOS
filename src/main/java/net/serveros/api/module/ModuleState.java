package net.serveros.api.module;

/**
 * Lifecycle states of a ServerOS module.
 */
public enum ModuleState {
    /**
     * Module is discovered but not yet loaded.
     */
    UNLOADED,

    /**
     * Module has completed its initial load phase.
     */
    LOADED,

    /**
     * Module is enabled and actively serving requests, listeners, and commands.
     */
    ENABLED,

    /**
     * Module has been cleanly disabled.
     */
    DISABLED,

    /**
     * Module failed during one of its lifecycle phases.
     */
    FAILED
}
