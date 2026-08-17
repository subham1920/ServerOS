package net.serveros.modules.tpa.model;

/**
 * Result outcomes for TPA operations.
 */
public enum TpaResult {
    SUCCESS,
    SELF_REQUEST,
    TARGET_OFFLINE,
    REQUEST_COOLDOWN,
    ALREADY_PENDING,
    TARGET_DISABLED_TPA,
    NO_PENDING_REQUEST,
    MULTIPLE_REQUESTS,
    REQUEST_EXPIRED,
    ALREADY_RESOLVED,
    ERROR;

    public boolean isSuccess() {
        return this == SUCCESS;
    }
}
