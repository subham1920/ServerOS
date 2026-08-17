package net.serveros.core.storage;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.provider.JsonStorageProvider;
import net.serveros.core.storage.provider.YamlStorageProvider;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * High-level storage service routing requests to the configured {@link StorageProvider}.
 */
public class StorageService {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private StorageProvider activeProvider;

    public StorageService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Storage");
    }

    public void init() {
        String configuredType = plugin.getConfigurationService().getMainConfig().getString("serveros.storage.type", "yaml");
        StorageType type = StorageType.fromString(configuredType);

        String dataFolderName = plugin.getConfigurationService().getMainConfig().getString("serveros.storage.data-folder", "data");
        File dataDir = new File(plugin.getDataFolder(), dataFolderName);
        if (!dataDir.exists()) {
            dataDir.mkdirs();
        }

        switch (type) {
            case JSON -> this.activeProvider = new JsonStorageProvider(dataDir);
            case YAML -> this.activeProvider = new YamlStorageProvider(dataDir);
            default -> {
                logger.warn("Storage type " + type + " is not yet active in Phase 0. Falling back to YAML.");
                this.activeProvider = new YamlStorageProvider(dataDir);
            }
        }

        try {
            activeProvider.init().join();
            logger.info("Storage initialized with backend: " + activeProvider.getType().name());
        } catch (Exception e) {
            logger.severe("Failed to initialize storage provider: " + e.getMessage(), e);
        }
    }

    public void shutdown() {
        if (activeProvider != null) {
            try {
                activeProvider.close().join();
                logger.info("Storage provider cleanly shut down.");
            } catch (Exception e) {
                logger.severe("Error during storage provider shutdown: " + e.getMessage(), e);
            }
        }
    }

    public CompletableFuture<Optional<Map<String, Object>>> loadData(String category, String key) {
        return activeProvider.loadData(category, key);
    }

    public CompletableFuture<Void> saveData(String category, String key, Map<String, Object> data) {
        return activeProvider.saveData(category, key, data);
    }

    public CompletableFuture<Boolean> deleteData(String category, String key) {
        return activeProvider.deleteData(category, key);
    }

    public CompletableFuture<List<String>> listKeys(String category) {
        return activeProvider.listKeys(category);
    }

    public CompletableFuture<Boolean> hasData(String category, String key) {
        return activeProvider.hasData(category, key);
    }

    public StorageProvider getActiveProvider() {
        return activeProvider;
    }

    public void setProvider(StorageProvider provider) {
        this.activeProvider = Objects.requireNonNull(provider, "provider cannot be null");
        logger.info("Storage provider switched to: " + provider.getType().name());
    }
}
