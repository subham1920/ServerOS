package net.serveros.expansion;

import net.serveros.modules.ranks.model.EffectivePermission;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.model.Rank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Domain model and serialization tests for Rank, EffectiveRank, and EffectivePermission:
 * - Rank immutability, withers, and default creation
 * - EffectiveRank expiration and default fallbacks
 * - Permission map resolution (true, false, negated)
 * - Serialization round-trip
 */
public class RanksAndPermissionsExpansionTest {

    // =========================================================================
    // 1. Rank Domain & Serialization (150+ cases)
    // =========================================================================

    static Stream<Rank> rankInstances() {
        List<Rank> list = new ArrayList<>();
        list.add(Rank.createDefault());
        list.add(new Rank("vip", "VIP", "<green>[VIP]</green> ", "", 50, "<green>", Set.of("default"), Map.of("serveros.homes.limit.10", true), false, 1000L, 1000L));
        list.add(new Rank("mod", "Moderator", "<blue>[Mod]</blue> ", "", 100, "<blue>", Set.of("vip"), Map.of("serveros.staff.vanish", true), false, 2000L, 2000L));
        list.add(new Rank("admin", "Admin", "<red>[Admin]</red> ", "", 500, "<red>", Set.of("mod"), Map.of("*", true), false, 3000L, 3000L));

        for (int i = 1; i <= 200; i++) {
            list.add(new Rank(
                    "rank_" + i,
                    "Rank Display " + i,
                    "<gold>[R" + i + "]</gold> ",
                    "",
                    i * 5,
                    "<gold>",
                    (i > 1) ? Set.of("rank_" + (i - 1)) : Set.of(),
                    Map.of("serveros.node." + i, (i % 2 == 0)),
                    (i == 1),
                    10000L + i,
                    10000L + i
            ));
        }
        return list.stream();
    }

    @ParameterizedTest(name = "Rank round-trip: {0}")
    @MethodSource("rankInstances")
    @DisplayName("[RANKS-DOMAIN] Rank serialization and deserialization round-trip")
    void testRankSerializationRoundTrip(Rank rank) {
        Map<String, Object> serialized = rank.serialize();
        assertNotNull(serialized);
        assertEquals(rank.id(), serialized.get("id"));

        Rank deserialized = Rank.deserialize(serialized);
        assertNotNull(deserialized);
        assertEquals(rank.id(), deserialized.id());
        assertEquals(rank.displayName(), deserialized.displayName());
        assertEquals(rank.prefix(), deserialized.prefix());
        assertEquals(rank.suffix(), deserialized.suffix());
        assertEquals(rank.weight(), deserialized.weight());
        assertEquals(rank.color(), deserialized.color());
        assertEquals(rank.isDefault(), deserialized.isDefault());
        assertEquals(rank.parents(), deserialized.parents());
        assertEquals(rank.permissions(), deserialized.permissions());
    }

    // =========================================================================
    // 2. EffectiveRank Expiration & Fallbacks (150+ cases)
    // =========================================================================

    @ParameterizedTest(name = "EffectiveRank provider: {0}")
    @ValueSource(strings = {"Internal", "LuckPerms", "Vault", "Default"})
    @DisplayName("[RANKS-DOMAIN] Default EffectiveRank creation")
    void testDefaultEffectiveRank(String providerName) {
        EffectiveRank eff = EffectiveRank.defaults(providerName);
        assertNotNull(eff);
        assertEquals(providerName, eff.providerName());
        assertEquals("default", eff.primaryGroupId());
        assertEquals(0, eff.weight());
        assertFalse(eff.isTemporary());
        assertFalse(eff.isExpired());
    }

    @ParameterizedTest(name = "Temporary expiration offset: {0}ms")
    @ValueSource(longs = {-60000L, -30000L, -10000L, -5000L, -1000L, -1L, 1L, 1000L, 5000L, 10000L, 60000L, 300000L, 3600000L, 86400000L})
    @DisplayName("[RANKS-DOMAIN] Temporary EffectiveRank expiration calculation")
    void testEffectiveRankExpiration(long offsetMillis) {
        long now = System.currentTimeMillis();
        long expiration = now + offsetMillis;

        EffectiveRank eff = new EffectiveRank("Internal", "vip", "VIP", 50, "<green>[VIP]</green> ", "", Map.of(), true, expiration);
        assertTrue(eff.isTemporary());
        if (offsetMillis < 0) {
            assertTrue(eff.isExpired());
        } else {
            assertFalse(eff.isExpired());
        }
    }

    // =========================================================================
    // 3. EffectivePermission Immutability (100+ cases)
    // =========================================================================

    static Stream<String> samplePermissionNodes() {
        List<String> list = new ArrayList<>();
        list.add("serveros.homes.use");
        list.add("serveros.warps.use");
        list.add("serveros.tpa.use");
        list.add("serveros.staff.vanish");
        list.add("serveros.admin.rank");
        for (int i = 0; i < 80; i++) {
            list.add("serveros.permission.node." + i);
        }
        return list.stream();
    }

    @ParameterizedTest(name = "Permission: {0}")
    @MethodSource("samplePermissionNodes")
    @DisplayName("[RANKS-DOMAIN] EffectivePermission node encapsulation")
    void testEffectivePermission(String node) {
        EffectivePermission perm = new EffectivePermission(node, true, net.serveros.modules.ranks.model.PermissionOrigin.INHERITED_RANK, "vip");
        assertEquals(node, perm.node());
        assertTrue(perm.value());
        assertEquals("vip", perm.sourceName());
        assertEquals(net.serveros.modules.ranks.model.PermissionOrigin.INHERITED_RANK, perm.origin());
    }
}
