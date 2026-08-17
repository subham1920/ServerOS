package net.serveros.core.storage.provider;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageProvider;
import net.serveros.core.storage.StorageType;
import net.serveros.core.util.ValidationUtils;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * File-based asynchronous JSON storage provider with atomic writes and path-traversal prevention.
 */
public class JsonStorageProvider implements StorageProvider {

    private static final Type MAP_TYPE = new TypeToken<Map<String, Object>>() {}.getType();

    private final File baseDirectory;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;
    private final Gson gson;

    public JsonStorageProvider(File baseDirectory) {
        this.baseDirectory = Objects.requireNonNull(baseDirectory, "baseDirectory cannot be null");
        this.logger = new ServerOSLogger("Storage:JSON");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }

    @Override
    public CompletableFuture<Void> init() {
        return CompletableFuture.runAsync(() -> {
            if (!baseDirectory.exists()) {
                baseDirectory.mkdirs();
            }
            logger.debug("JSON storage provider initialized at: " + baseDirectory.getAbsolutePath());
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
        File file = new File(catDir, key + ".json");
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

                try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
                    Map<String, Object> data = gson.fromJson(reader, MAP_TYPE);
                    return Optional.ofNullable(data);
                }
            } catch (Exception e) {
                logger.severe("Error loading JSON data for [" + category + "/" + key + "]: " + e.getMessage(), e);
                return Optional.empty();
            }
        }, ioExecutor);
    }

    @Override
    public CompletableFuture<Void> saveData(String category, String key, Map<String, Object> data) {
        return CompletableFuture.runAsync(() -> {
            try {
                File file = getTargetFile(category, key);
                File tempFile = new File(file.getParentFile(), file.getName() + ".tmp");

                try (Writer writer = new OutputStreamWriter(new FileOutputStream(tempFile), StandardCharsets.UTF_8)) {
                    gson.toJson(data != null ? data : Collections.emptyMap(), writer);
                }

                Files.move(tempFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception e) {
                logger.severe("Error saving JSON data for [" + category + "/" + key + "]: " + e.getMessage(), e);
                throw new RuntimeException("Failed to persist JSON data", e);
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
                logger.severe("Error deleting JSON data for [" + category + "/" + key + "]: " + e.getMessage(), e);
                return false;
            }
        }, ioExecutor);
    }

    @Override
    public CompletableFuture<List<String>> listKeys(String category) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                File catDir = getCategoryDirectory(category);
                File[] files = catDir.listFiles((dir, name) -> name.endsWith(".json") && !name.endsWith(".tmp"));
                if (files == null) {
                    return List.of();
                }
                List<String> keys = new ArrayList<>();
                for (File f : files) {
                    String name = f.getName();
                    keys.add(name.substring(0, name.length() - 5));
                }
                return keys;
            } catch (Exception e) {
                logger.severe("Error listing JSON keys in [" + category + "]: " + e.getMessage(), e);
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

    @Override
    public StorageType getType() {
        return StorageType.JSON;
    }
}
