package net.serveros.modules.ranks.model;

import java.util.Objects;

/**
 * Domain record describing a resolved permission node on a player or rank with source metadata.
 */
public record EffectivePermission(
        String node,
        boolean value,
        PermissionOrigin origin,
        String sourceName
) {

    public EffectivePermission {
        Objects.requireNonNull(node, "node cannot be null");
        origin = origin != null ? origin : PermissionOrigin.BUKKIT_DEFAULT;
        sourceName = sourceName != null ? sourceName : "System";
    }
}
