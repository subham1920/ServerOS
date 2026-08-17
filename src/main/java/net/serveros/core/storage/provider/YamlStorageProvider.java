package net.serveros.core.storage.provider;

import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageProvider;
import net.serveros.core.storage.StorageType;
import net.serveros.core.util.ValidationUtils;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * File-based asynchronous YAML storage provider with atomic writes and path-traversal prevention.
 */
public class YamlStorageProvider implements StorageProvider {

    private final File baseDirectory;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    public YamlStorageProvider(File baseDirectory) {
        this.baseDirectory = Objects.requireNonNull(baseDirectory, "baseDirectory cannot be null");
        this.logger = new ServerOSLogger("Storage:YAML");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    @Override
    public CompletableFuture<Void> init() {
        return CompletableFuture.runAsync(() -> {
            if (!baseDirectory.exists()) {
                baseDirectory.mkdirs();
            }
            logger.debug("YAML storage provider initialized at: " + baseDirectory.getAbsolutePath());
        }, ioExecutor);
    }

    @Override
    public CompletableFuture<Void> close() {
        return CompletableFuture.runAsync(ioExecutor::shutdown, ioExecutor);
    }

    private File getCategoryDirectory(String category) {
        if (!ValidationUtils.isValidStorageKey(category)) {
            throw new IllegalArgumentException("Invalid storage category: " + category);
        }
        File catDir = new File(baseDirectory, category);
        if (!catDir.exists()) {
            catDir.mkdirs();
        }
        return catDir;
    }

    private File getTargetFile(String category, String key) {
        if (!ValidationUtils.isValidStorageKey(key)) {
            throw new IllegalArgumentException("Invalid storage key: " + key);
        }
        File catDir = getCategoryDirectory(category);
        File file = new File(catDir, key + ".yml");
        // Verify canonical path to prevent directory traversal
        try {
            if (!file.getCanonicalPath().startsWith(baseDirectory.getCanonicalPath())) {
                throw new SecurityException("Path traversal attempt detected for key: " + key);
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to verify canonical path", e);
        }
        return file;
    }

    @Override
    public CompletableFuture<Optional<Map<String, Object>>> loadData(String category, String key) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                File file = getTargetFile(category, key);
                if (!file.exists()) {
                    return Optional.empty();
                }

                YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
                Map<String, Object> values = sectionToMap(config);
                return Optional.of(values);
            } catch (Exception e) {
                logger.severe("Error loading YAML data for [" + category + "/" + key + "]: " + e.getMessage(), e);
                return Optional.empty();
            }
        }, ioExecutor);
    }

    @Override
    public CompletableFuture<Void> saveData(String category, String key, Map<String, Object> data) {
        return CompletableFuture.runAsync(() -> {
            try {
                File file = getTargetFile(category, key);
                YamlConfiguration config = new YamlConfiguration();
                if (data != null) {
                    for (Map.Entry<String, Object> entry : data.entrySet()) {
                        config.set(entry.getKey(), entry.getValue());
                    }
                }

                File tempFile = new File(file.getParentFile(), file.getName() + ".tmp");
                config.save(tempFile);
                Files.move(tempFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception e) {
                logger.severe("Error saving YAML data for [" + category + "/" + key + "]: " + e.getMessage(), e);
                throw new RuntimeException("Failed to persist YAML data", e);
            }
        }, ioExecutor);
    }

    @Override
    public CompletableFuture<Boolean> deleteData(String category, String key) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                File file = getTargetFile(category, key);
                if (file.exists()) {
                    return file.delete();
                }
                return false;
            } catch (Exception e) {
                logger.severe("Error deleting YAML data for [" + category + "/" + key + "]: " + e.getMessage(), e);
                return false;
            }
        }, ioExecutor);
    }

    @Override
    public CompletableFuture<List<String>> listKeys(String category) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                File catDir = getCategoryDirectory(category);
                File[] files = catDir.listFiles((dir, name) -> name.endsWith(".yml") && !name.endsWith(".tmp"));
                if (files == null) {
                    return List.of();
                }
                List<String> keys = new ArrayList<>();
                for (File f : files) {
                    String name = f.getName();
                    keys.add(name.substring(0, name.length() - 4));
                }
                return keys;
            } catch (Exception e) {
                logger.severe("Error listing YAML keys in [" + category + "]: " + e.getMessage(), e);
                return List.of();
            }
        }, ioExecutor);
    }

    @Override
    public CompletableFuture<Boolean> hasData(String category, String key) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                File file = getTargetFile(category, key);
                return file.exists();
            } catch (Exception e) {
                return false;
            }
        }, ioExecutor);
    }

    private Map<String, Object> sectionToMap(org.bukkit.configuration.ConfigurationSection section) {
        Map<String, Object> map = new HashMap<>();
        if (section == null) {
            return map;
        }
        for (String key : section.getKeys(false)) {
            Object val = section.get(key);
            if (val instanceof org.bukkit.configuration.ConfigurationSection subSection) {
                map.put(key, sectionToMap(subSection));
            } else {
                map.put(key, val);
            }
        }
        return map;
    }

    @Override
    public StorageType getType() {
        return StorageType.YAML;
    }
}
