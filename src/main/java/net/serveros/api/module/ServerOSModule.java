package net.serveros.api.module;

/**
 * Contract defining an internal module in ServerOS.
 * Each module has an isolated lifecycle and declares dependencies.
 */
public interface ServerOSModule {

    /**
     * Gets the metadata defining this module.
     *
     * @return Module metadata
     */
    ModuleMetadata getMetadata();

    /**
     * Gets the unique identifier of this module.
     *
     * @return module ID
     */
    default String getId() {
        return getMetadata().id();
    }

    /**
     * Gets the display name of this module.
     *
     * @return module display name
     */
    default String getDisplayName() {
        return getMetadata().displayName();
    }

    /**
     * Called during early plugin load to initialize module resources.
     */
    void onLoad();

    /**
     * Called when the module is being enabled.
     * Module should register commands, event listeners, and tasks here.
     */
    void onEnable();

    /**
     * Called when the module is being disabled.
     * Module should unregister listeners, cancel tasks, and flush state here.
     */
    void onDisable();

    /**
     * Called when ServerOS is reloaded.
     * Modules can refresh configurations and caches here.
     */
    void onReload();

    /**
     * Gets the current lifecycle state of this module.
     *
     * @return Current state
     */
    ModuleState getState();
}
