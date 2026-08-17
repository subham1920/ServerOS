package net.serveros.modules.players.punishment.model;

/**
 * Classification of moderation actions differentiating between active restrictions and instantaneous/historical events.
 */
public enum PunishmentType {
    /**
     * Permanent ban preventing login.
     */
    BAN(true),

    /**
     * Temporary ban preventing login until expiration.
     */
    TEMP_BAN(true),

    /**
     * Permanent mute preventing chat and private messaging.
     */
    MUTE(true),

    /**
     * Temporary mute preventing chat until expiration.
     */
    TEMP_MUTE(true),

    /**
     * Player freeze locking positional movement and interactions.
     */
    FREEZE(true),

    /**
     * Recorded warning for threshold escalation (historical).
     */
    WARN(false),

    /**
     * Instantaneous disconnect from the server (historical).
     */
    KICK(false);

    private final boolean restrictive;

    PunishmentType(boolean restrictive) {
        this.restrictive = restrictive;
    }

    /**
     * Whether this punishment acts as an active ongoing restriction.
     */
    public boolean isRestrictive() {
        return restrictive;
    }
}
