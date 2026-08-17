package net.serveros.api.module;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.logging.ServerOSLogger;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Base implementation of {@link ServerOSModule} providing common utilities,
 * logging, configuration management, and listener auto-cleanup.
 */
public abstract class AbstractModule implements ServerOSModule {

    private final ModuleMetadata metadata;
    protected final ServerOSPlugin plugin;
    protected final ServerOSLogger logger;
    private final List<Listener> registeredListeners = new ArrayList<>();
    private ModuleState state = ModuleState.UNLOADED;
    private ConfigFile moduleConfig;

    protected AbstractModule(ServerOSPlugin plugin, ModuleMetadata metadata) {
        this.plugin = Objects.requireNonNull(plugin, "Plugin instance cannot be null");
        this.metadata = Objects.requireNonNull(metadata, "Metadata cannot be null");
        this.logger = new ServerOSLogger(metadata.displayName());
    }

    @Override
    public ModuleMetadata getMetadata() {
        return metadata;
    }

    @Override
    public ModuleState getState() {
        return state;
    }

    /**
     * Internal method used by ModuleManager to transition state.
     *
     * @param state New module state
     */
    public void setState(ModuleState state) {
        this.state = state;
    }

    @Override
    public void onLoad() {
        // Optional override
    }

    @Override
    public void onEnable() {
        // Optional override
    }

    @Override
    public void onDisable() {
        unregisterAllListeners();
    }

    @Override
    public void onReload() {
        if (moduleConfig != null) {
            moduleConfig.reload();
        }
    }

    /**
     * Registers a Bukkit event listener tied to this module.
     * The listener will automatically be unregistered when this module is disabled.
     *
     * @param listener The listener to register
     */
    protected void registerListener(Listener listener) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
        registeredListeners.add(listener);
    }

    /**
     * Unregisters all listeners registered by this module.
     */
    protected void unregisterAllListeners() {
        for (Listener listener : registeredListeners) {
            HandlerList.unregisterAll(listener);
        }
        registeredListeners.clear();
    }

    /**
     * Gets or loads the module-specific configuration file (e.g. plugins/ServerOS/modules/&lt;id&gt;.yml).
     *
     * @return ConfigFile for this module
     */
    public ConfigFile getModuleConfig() {
        if (moduleConfig == null) {
            moduleConfig = plugin.getConfigurationService().getModuleConfig(getId());
        }
        return moduleConfig;
    }

    public ServerOSPlugin getPlugin() {
        return plugin;
    }

    public ServerOSLogger getLogger() {
        return logger;
    }

    public List<Listener> getRegisteredListeners() {
        return Collections.unmodifiableList(registeredListeners);
    }
}
