package net.serveros.core.config;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;

import java.io.File;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages core configurations and module-specific configuration files.
 */
public class ConfigurationService {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private final Map<String, ConfigFile> moduleConfigs = new ConcurrentHashMap<>();

    private ConfigFile mainConfig;
    private ConfigFile messagesConfig;
    private ConfigFile modulesConfig;

    public ConfigurationService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("ConfigService");
    }

    /**
     * Initializes core configuration files.
     */
    public void init() {
        mainConfig = new ConfigFile(plugin, new File(plugin.getDataFolder(), "config.yml"), "config.yml");
        messagesConfig = new ConfigFile(plugin, new File(plugin.getDataFolder(), "messages.yml"), "messages.yml");
        modulesConfig = new ConfigFile(plugin, new File(plugin.getDataFolder(), "modules.yml"), "modules.yml");

        // Sync debug flag with ServerOSLogger
        boolean debug = mainConfig.getBoolean("serveros.debug", false);
        ServerOSLogger.setDebugEnabled(debug);

        logger.debug("Configuration files initialized successfully.");
    }

    /**
     * Reloads all configuration files from disk.
     *
     * @return Time taken to reload in milliseconds
     */
    public long reloadAll() {
        long start = System.currentTimeMillis();

        if (mainConfig != null) {
            mainConfig.reload();
            boolean debug = mainConfig.getBoolean("serveros.debug", false);
            ServerOSLogger.setDebugEnabled(debug);
        }
        if (messagesConfig != null) {
            messagesConfig.reload();
        }
        if (modulesConfig != null) {
            modulesConfig.reload();
        }

        for (ConfigFile moduleConfig : moduleConfigs.values()) {
            moduleConfig.reload();
        }

        long elapsed = System.currentTimeMillis() - start;
        logger.info("All configuration files reloaded in " + elapsed + "ms.");
        return elapsed;
    }

    /**
     * Gets or loads a configuration file for a specific module under plugins/ServerOS/modules/&lt;moduleId&gt;.yml.
     *
     * @param moduleId Module identifier
     * @return ConfigFile for the module
     */
    public ConfigFile getModuleConfig(String moduleId) {
        return moduleConfigs.computeIfAbsent(moduleId, id -> {
            File modulesFolder = new File(plugin.getDataFolder(), "modules");
            if (!modulesFolder.exists()) {
                modulesFolder.mkdirs();
            }
            File file = new File(modulesFolder, id + ".yml");
            String resourcePath = "modules/" + id + ".yml";
            return new ConfigFile(plugin, file, resourcePath);
        });
    }

    public ConfigFile getMainConfig() {
        return mainConfig;
    }

    public ConfigFile getMessagesConfig() {
        return messagesConfig;
    }

    public ConfigFile getModulesConfig() {
        return modulesConfig;
    }

    public boolean isModuleEnabledInConfig(String moduleId) {
        if (modulesConfig == null) {
            return false;
        }
        return modulesConfig.getBoolean("modules." + moduleId + ".enabled", false);
    }
}
