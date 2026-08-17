package net.serveros.modules.players.punishment.model;

/**
 * Result outcomes for player moderation actions.
 */
public enum ModerationResult {
    SUCCESS,
    NO_PERMISSION,
    INSUFFICIENT_AUTHORITY,
    PLAYER_NOT_FOUND,
    ALREADY_PUNISHED,
    NOT_PUNISHED,
    INVALID_DURATION,
    STORAGE_ERROR;

    public boolean isSuccess() {
        return this == SUCCESS;
    }
}
