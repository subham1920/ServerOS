package net.serveros.modules.warps.model;

/**
 * Status classification representing warp destination safety and world availability.
 */
public enum WarpStatus {
    AVAILABLE,
    WORLD_UNAVAILABLE,
    UNSAFE_LAVA,
    UNSAFE_FIRE,
    UNSAFE_SUFFOCATION,
    UNSAFE_VOID,
    UNSAFE_LOCATION,
    NO_PERMISSION;

    public boolean isTeleportable() {
        return this == AVAILABLE;
    }

    public String getMessageKey() {
        return switch (this) {
            case AVAILABLE -> "warps.teleport.safe";
            case WORLD_UNAVAILABLE -> "warps.teleport.world-unavailable";
            case UNSAFE_LAVA -> "warps.teleport.unsafe-lava";
            case UNSAFE_FIRE -> "warps.teleport.unsafe-fire";
            case UNSAFE_SUFFOCATION -> "warps.teleport.unsafe-suffocation";
            case UNSAFE_VOID -> "warps.teleport.unsafe-void";
            case UNSAFE_LOCATION -> "warps.teleport.unsafe-location";
            case NO_PERMISSION -> "general.no-permission";
        };
    }
}
