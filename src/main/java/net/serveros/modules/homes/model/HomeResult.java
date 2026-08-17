package net.serveros.modules.homes.model;

/**
 * Result outcomes for Home creation, update, and deletion operations.
 */
public enum HomeResult {
    SUCCESS,
    LIMIT_REACHED,
    DUPLICATE_NAME,
    INVALID_NAME,
    NAME_TOO_LONG,
    INVALID_LOCATION,
    NOT_FOUND,
    STORAGE_ERROR;

    public boolean isSuccess() {
        return this == SUCCESS;
    }
}
