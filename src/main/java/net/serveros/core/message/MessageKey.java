package net.serveros.core.message;

/**
 * Standard message keys defined in messages.yml.
 */
public final class MessageKey {

    public static final String PREFIX = "prefix";

    // General
    public static final String NO_PERMISSION = "general.no-permission";
    public static final String PLAYER_ONLY = "general.player-only";
    public static final String CONSOLE_ONLY = "general.console-only";
    public static final String PLAYER_NOT_FOUND = "general.player-not-found";
    public static final String INVALID_ARGUMENTS = "general.invalid-arguments";
    public static final String COMMAND_COOLDOWN = "general.command-cooldown";
    public static final String UNKNOWN_SUBCOMMAND = "general.unknown-subcommand";

    // Core
    public static final String RELOAD_STARTED = "core.reload-started";
    public static final String RELOAD_SUCCESS = "core.reload-success";
    public static final String RELOAD_FAILED = "core.reload-failed";
    public static final String VERSION = "core.version";
    public static final String DEBUG_TOGGLED = "core.debug-toggled";
    public static final String STATUS_ENABLED = "core.status-enabled";
    public static final String STATUS_DISABLED = "core.status-disabled";
    public static final String MODULE_LIST_HEADER = "core.module-list-header";
    public static final String MODULE_ENTRY = "core.module-entry";
    public static final String SYSTEM_INFO = "core.system-info";

    private MessageKey() {
    }
}
