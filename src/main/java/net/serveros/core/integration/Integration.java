package net.serveros.core.integration;

/**
 * Contract for third-party plugin integrations (e.g. LuckPerms, Vault).
 */
public interface Integration {

    /**
     * Gets the unique name of this integration.
     *
     * @return Integration name
     */
    String getName();

    /**
     * Checks if the required target plugin is present and enabled on the server.
     *
     * @return true if target plugin is available
     */
    boolean isAvailable();

    /**
     * Checks if ServerOS is currently hooked into the target plugin.
     *
     * @return true if successfully hooked
     */
    boolean isHooked();

    /**
     * Attempts to initialize and hook into the target plugin.
     *
     * @return true if hook was successful
     */
    boolean initialize();

    /**
     * Unhooks and cleans up integration state on disable.
     */
    void shutdown();
}
