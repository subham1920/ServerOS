package net.serveros.core.storage;

/**
 * Supported storage backends in ServerOS.
 */
public enum StorageType {
    YAML,
    JSON,
    SQLITE,
    MYSQL;

    public static StorageType fromString(String name) {
        if (name == null) {
            return YAML;
        }
        try {
            return valueOf(name.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return YAML;
        }
    }
}
