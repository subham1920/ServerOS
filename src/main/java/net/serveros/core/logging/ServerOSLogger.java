package net.serveros.core.logging;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Standardized logger for ServerOS core and modules.
 * Outputs formatted messages such as {@code [ServerOS]} or {@code [ServerOS:Homes]}.
 */
public class ServerOSLogger {

    private static final Logger BUKKIT_LOGGER = Logger.getLogger("ServerOS");
    private static volatile boolean debugEnabled = false;

    private final String prefix;

    public ServerOSLogger(String componentName) {
        Objects.requireNonNull(componentName, "componentName cannot be null");
        if (componentName.isBlank() || componentName.equalsIgnoreCase("Core")) {
            this.prefix = "[ServerOS] ";
        } else {
            this.prefix = "[ServerOS:" + componentName + "] ";
        }
    }

    public static boolean isDebugEnabled() {
        return debugEnabled;
    }

    public static void setDebugEnabled(boolean debug) {
        debugEnabled = debug;
    }

    public void info(String message) {
        BUKKIT_LOGGER.info(prefix + message);
    }

    public void warn(String message) {
        BUKKIT_LOGGER.warning(prefix + message);
    }

    public void warning(String message) {
        BUKKIT_LOGGER.warning(prefix + message);
    }

    public void severe(String message) {
        BUKKIT_LOGGER.severe(prefix + message);
    }

    public void severe(String message, Throwable throwable) {
        BUKKIT_LOGGER.log(Level.SEVERE, prefix + message, throwable);
    }

    public void debug(String message) {
        if (debugEnabled) {
            BUKKIT_LOGGER.info(prefix + "[DEBUG] " + message);
        }
    }

    public void debug(String message, Throwable throwable) {
        if (debugEnabled) {
            BUKKIT_LOGGER.log(Level.INFO, prefix + "[DEBUG] " + message, throwable);
        }
    }
}
