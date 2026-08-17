package net.serveros.modules.spawn.model;

import net.serveros.core.location.TeleportSafetyStatus;

/**
 * Detailed accessibility and safety status of a spawn destination.
 */
public enum SpawnStatus {
    AVAILABLE,
    WORLD_UNAVAILABLE,
    UNSAFE_LAVA,
    UNSAFE_FIRE,
    UNSAFE_SUFFOCATION,
    UNSAFE_VOID,
    UNSAFE_LOCATION;

    public boolean isTeleportable() {
        return this == AVAILABLE;
    }

    public String getMessageKey() {
        return switch (this) {
            case AVAILABLE -> "general.teleport.safe";
            case WORLD_UNAVAILABLE -> "spawn.teleport.world-unavailable";
            case UNSAFE_LAVA -> "general.teleport.unsafe-lava";
            case UNSAFE_FIRE -> "general.teleport.unsafe-fire";
            case UNSAFE_SUFFOCATION -> "general.teleport.unsafe-suffocation";
            case UNSAFE_VOID -> "general.teleport.unsafe-void";
            case UNSAFE_LOCATION -> "general.teleport.unsafe-location";
        };
    }

    public static SpawnStatus fromSafetyStatus(TeleportSafetyStatus status) {
        if (status == null) {
            return UNSAFE_LOCATION;
        }
        return switch (status) {
            case SAFE -> AVAILABLE;
            case WORLD_UNAVAILABLE -> WORLD_UNAVAILABLE;
            case UNSAFE_LAVA -> UNSAFE_LAVA;
            case UNSAFE_FIRE -> UNSAFE_FIRE;
            case UNSAFE_SUFFOCATION -> UNSAFE_SUFFOCATION;
            case UNSAFE_VOID -> UNSAFE_VOID;
            case UNSAFE_LOCATION -> UNSAFE_LOCATION;
        };
    }
}
