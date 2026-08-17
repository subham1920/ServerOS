package net.serveros.core.location;

/**
 * Shared safety assessment for teleport destination positions.
 */
public enum TeleportSafetyStatus {
    SAFE,
    WORLD_UNAVAILABLE,
    UNSAFE_LAVA,
    UNSAFE_FIRE,
    UNSAFE_SUFFOCATION,
    UNSAFE_VOID,
    UNSAFE_LOCATION;

    public boolean isSafe() {
        return this == SAFE;
    }

    public String getMessageKey() {
        return switch (this) {
            case SAFE -> "general.teleport.safe";
            case WORLD_UNAVAILABLE -> "general.teleport.world-unavailable";
            case UNSAFE_LAVA -> "general.teleport.unsafe-lava";
            case UNSAFE_FIRE -> "general.teleport.unsafe-fire";
            case UNSAFE_SUFFOCATION -> "general.teleport.unsafe-suffocation";
            case UNSAFE_VOID -> "general.teleport.unsafe-void";
            case UNSAFE_LOCATION -> "general.teleport.unsafe-location";
        };
    }
}
