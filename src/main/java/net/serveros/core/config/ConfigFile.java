package net.serveros.core.config;

import net.serveros.core.logging.ServerOSLogger;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Thread-safe configuration file wrapper with atomic save support and embedded defaults.
 */
public class ConfigFile {

    private final JavaPlugin plugin;
    private final File file;
    private final String resourcePath;
    private final ServerOSLogger logger;
    private final ReentrantReadWriteLock lock = new ReentrantReadWriteLock();

    private YamlConfiguration config;

    public ConfigFile(JavaPlugin plugin, File file, String resourcePath) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.file = Objects.requireNonNull(file, "file cannot be null");
        this.resourcePath = resourcePath;
        this.logger = new ServerOSLogger("Config");
        reload();
    }

    /**
     * Reloads configuration from disk, copying defaults from the JAR resource if the file does not exist.
     */
    public final void reload() {
        lock.writeLock().lock();
        try {
            if (!file.exists()) {
                File parent = file.getParentFile();
                if (parent != null && !parent.exists()) {
                    parent.mkdirs();
                }

                if (resourcePath != null) {
                    try (InputStream in = plugin.getResource(resourcePath)) {
                        if (in != null) {
                            Files.copy(in, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
                        } else {
                            file.createNewFile();
                        }
                    }
                } else {
                    file.createNewFile();
                }
            }

            config = YamlConfiguration.loadConfiguration(file);

            // Apply default values from JAR resource if available
            if (resourcePath != null) {
                try (InputStream defConfigStream = plugin.getResource(resourcePath)) {
                    if (defConfigStream != null) {
                        YamlConfiguration defConfig = YamlConfiguration.loadConfiguration(
                                new InputStreamReader(defConfigStream, StandardCharsets.UTF_8)
                        );
                        config.setDefaults(defConfig);
                    }
                }
            }
        } catch (Exception e) {
            logger.severe("Could not load configuration file: " + file.getName(), e);
            if (config == null) {
                config = new YamlConfiguration();
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Saves the configuration to disk atomically.
     */
    public void save() {
        lock.writeLock().lock();
        try {
            File tempFile = new File(file.getParentFile(), file.getName() + ".tmp");
            config.save(tempFile);
            Files.move(tempFile.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            logger.severe("Could not save configuration file: " + file.getName(), e);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public FileConfiguration get() {
        lock.readLock().lock();
        try {
            return config;
        } finally {
            lock.readLock().unlock();
        }
    }

    public String getString(String path, String def) {
        lock.readLock().lock();
        try {
            return config.getString(path, def);
        } finally {
            lock.readLock().unlock();
        }
    }

    public int getInt(String path, int def) {
        lock.readLock().lock();
        try {
            return config.getInt(path, def);
        } finally {
            lock.readLock().unlock();
        }
    }

    public boolean getBoolean(String path, boolean def) {
        lock.readLock().lock();
        try {
            return config.getBoolean(path, def);
        } finally {
            lock.readLock().unlock();
        }
    }

    public double getDouble(String path, double def) {
        lock.readLock().lock();
        try {
            return config.getDouble(path, def);
        } finally {
            lock.readLock().unlock();
        }
    }

    public List<String> getStringList(String path) {
        lock.readLock().lock();
        try {
            return config.getStringList(path);
        } finally {
            lock.readLock().unlock();
        }
    }

    public ConfigurationSection getSection(String path) {
        lock.readLock().lock();
        try {
            return config.getConfigurationSection(path);
        } finally {
            lock.readLock().unlock();
        }
    }

    public void set(String path, Object value) {
        lock.writeLock().lock();
        try {
            config.set(path, value);
        } finally {
            lock.writeLock().unlock();
        }
    }

    public File getFile() {
        return file;
    }
}
