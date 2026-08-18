package net.serveros.core.util;

import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Security and input validation utilities to sanitize untrusted input and prevent vulnerabilities.
 */
public final class ValidationUtils {

    private static final Pattern PLAYER_NAME_PATTERN = Pattern.compile("^[a-zA-Z0-9_]{3,16}$");
    private static final Pattern SAFE_KEY_PATTERN = Pattern.compile("^[a-zA-Z0-9_\\-\\.\\s]+$");
    private static final double MAX_WORLD_COORD = 30_000_000.0;

    private ValidationUtils() {
    }

    /**
     * Checks if a string is a valid Minecraft player username.
     *
     * @param name Name to validate
     * @return true if valid
     */
    public static boolean isValidPlayerName(String name) {
        return name != null && PLAYER_NAME_PATTERN.matcher(name).matches();
    }

    /**
     * Checks if a string is a valid alphanumeric/safe storage identifier key.
     * Prevents path traversal characters such as "..", "/", "\\".
     *
     * @param key Key to validate
     * @return true if safe
     */
    public static boolean isValidStorageKey(String key) {
        if (key == null || key.isBlank() || key.contains("..") || key.contains("/") || key.contains("\\") || key.contains("\0") || key.contains("\n") || key.contains("\r") || key.contains("\t")) {
            return false;
        }
        return SAFE_KEY_PATTERN.matcher(key).matches();
    }

    /**
     * Safely attempts to parse a UUID string.
     *
     * @param uuidStr String representation of UUID
     * @return UUID if valid, null otherwise
     */
    public static UUID parseUUID(String uuidStr) {
        if (uuidStr == null || uuidStr.isBlank()) {
            return null;
        }
        try {
            return UUID.fromString(uuidStr);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Validates whether coordinate values are finite and within normal Minecraft bounds.
     *
     * @param x X coordinate
     * @param y Y coordinate
     * @param z Z coordinate
     * @return true if valid
     */
    public static boolean isValidCoordinates(double x, double y, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)) {
            return false;
        }
        if (Math.abs(x) > MAX_WORLD_COORD || Math.abs(z) > MAX_WORLD_COORD) {
            return false;
        }
        return y >= -2048.0 && y <= 2048.0;
    }
}
