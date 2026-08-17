package net.serveros.modules.ranks.model;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;

/**
 * Unified, provider-agnostic domain record representing a player's active resolved rank.
 * Consumed transparently by GUIs, Player Management, Staff Mode, and future Chat/Tablist modules.
 */
public record EffectiveRank(
        String providerName,
        String primaryGroupId,
        String displayName,
        int weight,
        String prefix,
        String suffix,
        Map<String, String> metadata,
        boolean isTemporary,
        long expirationTimestamp
) {

    public EffectiveRank {
        providerName = providerName != null ? providerName : "Internal";
        primaryGroupId = primaryGroupId != null ? primaryGroupId : "default";
        displayName = displayName != null ? displayName : primaryGroupId;
        prefix = prefix != null ? prefix : "";
        suffix = suffix != null ? suffix : "";
        metadata = metadata != null ? Collections.unmodifiableMap(metadata) : Collections.emptyMap();
    }

    public boolean isPermanent() {
        return !isTemporary || expirationTimestamp <= 0;
    }

    public boolean isExpired() {
        return isTemporary && expirationTimestamp > 0 && System.currentTimeMillis() >= expirationTimestamp;
    }

    public long getRemainingMillis() {
        if (isPermanent()) return -1;
        return Math.max(0, expirationTimestamp - System.currentTimeMillis());
    }

    public static EffectiveRank defaults(String providerName) {
        return new EffectiveRank(
                providerName,
                "default",
                "Default",
                0,
                "",
                "",
                Collections.emptyMap(),
                false,
                0
        );
    }
}
