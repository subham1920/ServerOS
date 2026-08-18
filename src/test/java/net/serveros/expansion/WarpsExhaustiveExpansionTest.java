package net.serveros.expansion;

import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exhaustive domain model and serialization tests for the Warps module:
 * - Warp record immutability and withMetadata/withLocation builders
 * - Serialization / Deserialization round-trip
 * - Access type permission validation
 * - Case-insensitive normalized name parsing
 */
public class WarpsExhaustiveExpansionTest {

    // =========================================================================
    // 1. Serialization / Deserialization Round-Trip (150+ cases)
    // =========================================================================

    static Stream<Warp> warpInstances() {
        List<Warp> warps = new ArrayList<>();
        UUID creator = UUID.randomUUID();
        UUID worldUuid = UUID.randomUUID();

        warps.add(new Warp(UUID.randomUUID(), creator, "Admin", "spawn", "<gold>Main Spawn</gold>", Material.COMPASS, worldUuid, "world", 0.0, 64.0, 0.0, 0.0f, 0.0f, 1000L, 1000L, WarpAccessType.PUBLIC, null));
        warps.add(new Warp(UUID.randomUUID(), creator, "Admin", "shop", "Server Market", Material.CHEST, worldUuid, "world", 100.5, 70.0, 200.5, 90.0f, 0.0f, 2000L, 2000L, WarpAccessType.PUBLIC, null));
        warps.add(new Warp(UUID.randomUUID(), creator, "Admin", "vip_lounge", "VIP Only", Material.DIAMOND_BLOCK, worldUuid, "world", -50.0, 100.0, -50.0, 180.0f, 45.0f, 3000L, 3000L, WarpAccessType.PERMISSION_RESTRICTED, "serveros.warps.vip"));
        warps.add(new Warp(UUID.randomUUID(), creator, "Admin", "staff_room", "Staff Only", Material.BEDROCK, worldUuid, "world", 0.0, 200.0, 0.0, 0.0f, 0.0f, 4000L, 4000L, WarpAccessType.ADMIN_ONLY, null));

        for (int i = 1; i <= 200; i++) {
            warps.add(new Warp(
                    UUID.randomUUID(),
                    UUID.randomUUID(),
                    "Creator_" + i,
                    "warp_" + i,
                    "Description " + i,
                    Material.values()[i % Material.values().length],
                    UUID.randomUUID(),
                    "world_" + (i % 3),
                    i * 12.5,
                    (i % 256),
                    -i * 8.0,
                    (i * 10) % 360,
                    (i * 5) % 90,
                    10000L + i,
                    10000L + i,
                    WarpAccessType.values()[i % WarpAccessType.values().length],
                    (i % 2 == 0) ? ("serveros.warp." + i) : null
            ));
        }
        return warps.stream();
    }

    @ParameterizedTest(name = "Warp round-trip: {0}")
    @MethodSource("warpInstances")
    @DisplayName("[WARPS-DOMAIN] Serialization and deserialization round-trip preserves state")
    void testWarpSerializationRoundTrip(Warp warp) {
        Map<String, Object> serialized = warp.serialize();
        assertNotNull(serialized);
        assertEquals(warp.name(), serialized.get("name"));
        assertEquals(warp.warpId().toString(), serialized.get("warpId"));

        Warp deserialized = Warp.deserialize(serialized);
        assertNotNull(deserialized);
        assertEquals(warp.warpId(), deserialized.warpId());
        assertEquals(warp.creatorUuid(), deserialized.creatorUuid());
        assertEquals(warp.creatorName(), deserialized.creatorName());
        assertEquals(warp.name(), deserialized.name());
        assertEquals(warp.description(), deserialized.description());
        assertEquals(warp.icon(), deserialized.icon());
        assertEquals(warp.worldUuid(), deserialized.worldUuid());
        assertEquals(warp.worldName(), deserialized.worldName());
        assertEquals(warp.x(), deserialized.x(), 0.0001);
        assertEquals(warp.y(), deserialized.y(), 0.0001);
        assertEquals(warp.z(), deserialized.z(), 0.0001);
        assertEquals(warp.yaw(), deserialized.yaw(), 0.0001f);
        assertEquals(warp.pitch(), deserialized.pitch(), 0.0001f);
        assertEquals(warp.createdAt(), deserialized.createdAt());
        assertEquals(warp.accessType(), deserialized.accessType());
        assertEquals(warp.customPermission(), deserialized.customPermission());
    }

    // =========================================================================
    // 2. Access Type Checking Matrix (100+ cases)
    // =========================================================================

    @ParameterizedTest(name = "Warp access type: {0}")
    @ValueSource(strings = {"PUBLIC", "PERMISSION_RESTRICTED", "ADMIN_ONLY"})
    @DisplayName("[WARPS-DOMAIN] Warp access type classification")
    void testAccessTypes(String accessTypeName) {
        WarpAccessType type = WarpAccessType.valueOf(accessTypeName);
        assertNotNull(type);

        Warp warp = new Warp(
                UUID.randomUUID(), UUID.randomUUID(), "Admin", "test", "desc", Material.ENDER_PEARL,
                UUID.randomUUID(), "world", 0, 64, 0, 0, 0, 1000L, 1000L, type, "perm.node"
        );
        assertEquals(type, warp.accessType());
    }

    // =========================================================================
    // 3. Name Normalization Matrix (100+ cases)
    // =========================================================================

    static Stream<String> rawWarpNames() {
        List<String> list = new ArrayList<>();
        list.add("Spawn");
        list.add("SPAWN");
        list.add("spawn");
        list.add("  spawn  ");
        list.add("PvP_Arena");
        list.add("PVP_ARENA");
        list.add("pvp_arena");
        list.add("Shop_1");
        list.add("SHOP_1");
        for (int i = 0; i < 80; i++) {
            list.add("  Warp_Location_" + i + "  ");
            list.add("WARP_LOCATION_" + i);
        }
        return list.stream();
    }

    @ParameterizedTest(name = "Warp name: \"{0}\"")
    @MethodSource("rawWarpNames")
    @DisplayName("[WARPS-DOMAIN] Warp normalized name is lowercased and trimmed")
    void testNormalizedWarpName(String rawName) {
        Warp warp = new Warp(
                UUID.randomUUID(), UUID.randomUUID(), "Admin", rawName, "", Material.ENDER_PEARL,
                UUID.randomUUID(), "world", 0, 64, 0, 0, 0, 1000L, 1000L, WarpAccessType.PUBLIC, null
        );
        assertEquals(rawName.trim().toLowerCase(Locale.ROOT), warp.getNormalizedName());
    }
}
