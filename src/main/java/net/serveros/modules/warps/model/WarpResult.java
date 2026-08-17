package net.serveros.modules.warps.model;

/**
 * Result outcomes for warp management and teleportation operations.
 */
public enum WarpResult {
    SUCCESS,
    NOT_FOUND,
    DUPLICATE_NAME,
    INVALID_NAME,
    NAME_TOO_LONG,
    LIMIT_REACHED,
    NO_PERMISSION,
    WORLD_UNAVAILABLE,
    UNSAFE_DESTINATION,
    STORAGE_ERROR;

    public boolean isSuccess() {
        return this == SUCCESS;
    }
}
