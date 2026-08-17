package net.serveros.modules.homes.model;

/**
 * Status classification for a home location.
 */
public enum HomeStatus {
    /**
     * Home is valid, safe, and ready for teleportation.
     */
    SAFE,

    /**
     * The world specified by worldUuid is not loaded or missing.
     */
    WORLD_UNAVAILABLE,

    /**
     * Destination feet or head block is inside lava.
     */
    UNSAFE_LAVA,

    /**
     * Destination feet or head block is inside fire or soul fire.
     */
    UNSAFE_FIRE,

    /**
     * Destination block would suffocate the player inside solid blocks.
     */
    UNSAFE_SUFFOCATION,

    /**
     * Destination coordinates are below minimum world height or into the void.
     */
    UNSAFE_VOID,

    /**
     * Destination contains general hazardous blocks (cactus, sweet berry bush, campfire, magma, or invalid ground).
     */
    UNSAFE_LOCATION;

    /**
     * Checks if this status is safe for teleportation.
     *
     * @return true if safe
     */
    public boolean isSafe() {
        return this == SAFE;
    }

    /**
     * Returns the message key describing this status.
     *
     * @return Message key in messages.yml
     */
    public String getMessageKey() {
        return switch (this) {
            case SAFE -> "homes.teleport.safe";
            case WORLD_UNAVAILABLE -> "homes.teleport.world-unavailable";
            case UNSAFE_LAVA -> "homes.teleport.unsafe-lava";
            case UNSAFE_FIRE -> "homes.teleport.unsafe-fire";
            case UNSAFE_SUFFOCATION -> "homes.teleport.unsafe-suffocation";
            case UNSAFE_VOID -> "homes.teleport.unsafe-void";
            case UNSAFE_LOCATION -> "homes.teleport.unsafe-location";
        };
    }
}
