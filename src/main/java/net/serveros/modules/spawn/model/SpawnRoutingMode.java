package net.serveros.modules.spawn.model;

import java.util.Locale;

/**
 * Strategy mode for routing player spawn requests across multi-world servers.
 */
public enum SpawnRoutingMode {
    GLOBAL_FIRST,
    WORLD_FIRST;

    public static SpawnRoutingMode fromString(String str) {
        if (str == null || str.isBlank()) {
            return GLOBAL_FIRST;
        }
        try {
            return valueOf(str.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return GLOBAL_FIRST;
        }
    }
}
