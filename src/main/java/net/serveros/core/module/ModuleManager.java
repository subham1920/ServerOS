package net.serveros.core.module;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.api.module.ModuleState;
import net.serveros.api.module.ServerOSModule;
import net.serveros.core.logging.ServerOSLogger;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages registration, dependency resolution (topological DAG sort), and lifecycle state of ServerOS modules.
 */
public class ModuleManager {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private final Map<String, ServerOSModule> registeredModules = new LinkedHashMap<>();
    private final List<ServerOSModule> sortedModules = new ArrayList<>();

    public ModuleManager(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("ModuleManager");
    }

    /**
     * Registers a module into the manager.
     *
     * @param module Module to register
     */
    public void registerModule(ServerOSModule module) {
        Objects.requireNonNull(module, "module cannot be null");
        String id = module.getId().toLowerCase();
        if (registeredModules.containsKey(id)) {
            logger.warn("Module with id '" + id + "' is already registered. Overwriting.");
        }
        registeredModules.put(id, module);
        logger.debug("Registered module: " + module.getDisplayName() + " (" + id + ")");
    }

    /**
     * Resolves dependencies across all registered modules and loads them.
     */
    public void loadModules() {
        resolveDependencyOrder();

        for (ServerOSModule module : sortedModules) {
            try {
                setModuleState(module, ModuleState.LOADED);
                module.onLoad();
                logger.debug("Loaded module: " + module.getDisplayName());
            } catch (Throwable t) {
                setModuleState(module, ModuleState.FAILED);
                logger.severe("Failed to load module " + module.getDisplayName() + ": " + t.getMessage(), t);
            }
        }
    }

    /**
     * Enables all registered modules that are configured as enabled in modules.yml.
     */
    public void enableModules() {
        for (ServerOSModule module : sortedModules) {
            String id = module.getId();
            boolean enabledInConfig = plugin.getConfigurationService().isModuleEnabledInConfig(id);

            if (!enabledInConfig) {
                setModuleState(module, ModuleState.DISABLED);
                logger.debug("Module " + module.getDisplayName() + " is disabled in modules.yml.");
                continue;
            }

            // Check if required dependencies are enabled
            boolean depsMet = true;
            for (String depId : module.getMetadata().dependencies()) {
                ServerOSModule dep = registeredModules.get(depId.toLowerCase());
                if (dep == null || dep.getState() != ModuleState.ENABLED) {
                    depsMet = false;
                    logger.warn("Cannot enable module " + module.getDisplayName() + ": missing required enabled dependency '" + depId + "'.");
                    break;
                }
            }

            if (!depsMet) {
                setModuleState(module, ModuleState.FAILED);
                continue;
            }

            try {
                module.onEnable();
                setModuleState(module, ModuleState.ENABLED);
                logger.info("Enabled module: " + module.getDisplayName() + " v" + module.getMetadata().version());
            } catch (Throwable t) {
                setModuleState(module, ModuleState.FAILED);
                logger.severe("Failed to enable module " + module.getDisplayName() + ": " + t.getMessage(), t);
            }
        }
    }

    /**
     * Disables all active modules in reverse dependency order.
     */
    public void disableModules() {
        List<ServerOSModule> reverseOrder = new ArrayList<>(sortedModules);
        Collections.reverse(reverseOrder);

        for (ServerOSModule module : reverseOrder) {
            if (module.getState() == ModuleState.ENABLED) {
                try {
                    module.onDisable();
                    setModuleState(module, ModuleState.DISABLED);
                    logger.info("Disabled module: " + module.getDisplayName());
                } catch (Throwable t) {
                    setModuleState(module, ModuleState.FAILED);
                    logger.severe("Error disabling module " + module.getDisplayName() + ": " + t.getMessage(), t);
                }
            }
        }
    }

    /**
     * Reloads all active modules.
     */
    public void reloadModules() {
        for (ServerOSModule module : sortedModules) {
            if (module.getState() == ModuleState.ENABLED) {
                try {
                    module.onReload();
                } catch (Throwable t) {
                    logger.severe("Error reloading module " + module.getDisplayName() + ": " + t.getMessage(), t);
                }
            }
        }
    }

    /**
     * Performs a topological sort on registered modules based on required and optional dependencies.
     */
    private void resolveDependencyOrder() {
        sortedModules.clear();
        Set<String> visited = new HashSet<>();
        Set<String> visiting = new HashSet<>();

        for (ServerOSModule module : registeredModules.values()) {
            if (!visited.contains(module.getId())) {
                visitModule(module, visited, visiting);
            }
        }
    }

    private void visitModule(ServerOSModule module, Set<String> visited, Set<String> visiting) {
        String id = module.getId();
        if (visiting.contains(id)) {
            logger.severe("Circular dependency detected involving module: " + id);
            return;
        }

        if (!visited.contains(id)) {
            visiting.add(id);

            // Visit required dependencies first
            for (String depId : module.getMetadata().dependencies()) {
                ServerOSModule dep = registeredModules.get(depId.toLowerCase());
                if (dep != null) {
                    visitModule(dep, visited, visiting);
                }
            }

            // Visit present optional dependencies
            for (String optDepId : module.getMetadata().optionalDependencies()) {
                ServerOSModule optDep = registeredModules.get(optDepId.toLowerCase());
                if (optDep != null) {
                    visitModule(optDep, visited, visiting);
                }
            }

            visiting.remove(id);
            visited.add(id);
            sortedModules.add(module);
        }
    }

    private void setModuleState(ServerOSModule module, ModuleState state) {
        if (module instanceof AbstractModule abstractModule) {
            abstractModule.setState(state);
        }
    }

    public Optional<ServerOSModule> getModule(String id) {
        return Optional.ofNullable(registeredModules.get(id.toLowerCase()));
    }

    public Collection<ServerOSModule> getModules() {
        return Collections.unmodifiableCollection(registeredModules.values());
    }

    public List<ServerOSModule> getSortedModules() {
        return Collections.unmodifiableList(sortedModules);
    }
}
