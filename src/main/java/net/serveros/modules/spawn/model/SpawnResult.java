package net.serveros.modules.spawn.model;

/**
 * Result outcomes for spawn operations and mutations.
 */
public enum SpawnResult {
    SUCCESS(true),
    NOT_FOUND(false),
    ALREADY_EXISTS(false),
    INVALID_NAME(false),
    INVALID_WORLD(false),
    INVALID_COORDINATES(false),
    UNSAFE_DESTINATION(false),
    STORAGE_ERROR(false),
    NO_PERMISSION(false),
    HIERARCHY_RESTRICTION(false);

    private final boolean success;

    SpawnResult(boolean success) {
        this.success = success;
    }

    public boolean isSuccess() {
        return success;
    }
}
