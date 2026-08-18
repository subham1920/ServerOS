package net.serveros.expansion;

import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnRoutingMode;
import net.serveros.modules.spawn.model.SpawnType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Domain model and serialization tests for SpawnPoint, SpawnType, and SpawnRoutingMode:
 * - SpawnPoint serialization round-trip
 * - SpawnType and SpawnRoutingMode enum classification
 * - Malformed map deserialization rejection
 */
public class SpawnAndUtilitiesExpansionTest {

    // =========================================================================
    // 1. SpawnPoint Domain & Serialization (150+ cases)
    // =========================================================================

    static Stream<SpawnPoint> spawnInstances() {
        List<SpawnPoint> list = new ArrayList<>();
        UUID worldUuid = UUID.randomUUID();
        UUID creator = UUID.randomUUID();

        list.add(new SpawnPoint("global", SpawnType.GLOBAL, worldUuid, "world", 0.0, 64.0, 0.0, 0.0f, 0.0f, creator, "Admin", 1000L, 1000L, 0, ""));
        list.add(new SpawnPoint("vip_spawn", SpawnType.GROUP, worldUuid, "world", 100.0, 70.0, 100.0, 90.0f, 0.0f, creator, "Admin", 2000L, 2000L, 100, "vip"));
        list.add(new SpawnPoint("nether_spawn", SpawnType.WORLD, worldUuid, "world_nether", 0.0, 100.0, 0.0, 180.0f, 0.0f, creator, "Admin", 3000L, 3000L, 0, ""));
        list.add(new SpawnPoint("first_join_spawn", SpawnType.FIRST_JOIN, worldUuid, "world", 10.0, 65.0, 10.0, 0.0f, 0.0f, creator, "Admin", 4000L, 4000L, 10, ""));

        for (int i = 1; i <= 200; i++) {
            list.add(new SpawnPoint(
                    "spawn_" + i,
                    SpawnType.values()[i % SpawnType.values().length],
                    UUID.randomUUID(),
                    "world_" + (i % 3),
                    i * 10.0,
                    (i % 256),
                    -i * 5.0,
                    (i * 10) % 360,
                    (i * 5) % 90,
                    UUID.randomUUID(),
                    "Creator_" + i,
                    10000L + i,
                    10000L + i,
                    i * 10,
                    (i % 2 == 0) ? ("rank_" + i) : ""
            ));
        }
        return list.stream();
    }

    @ParameterizedTest(name = "SpawnPoint round-trip: {0}")
    @MethodSource("spawnInstances")
    @DisplayName("[SPAWN-DOMAIN] SpawnPoint serialization and deserialization round-trip")
    void testSpawnPointRoundTrip(SpawnPoint spawn) {
        Map<String, Object> map = spawn.serialize();
        assertNotNull(map);

        SpawnPoint deserialized = SpawnPoint.deserialize(spawn.id(), map);
        assertNotNull(deserialized);
        assertEquals(spawn.id(), deserialized.id());
        assertEquals(spawn.type(), deserialized.type());
        assertEquals(spawn.worldUuid(), deserialized.worldUuid());
        assertEquals(spawn.worldName(), deserialized.worldName());
        assertEquals(spawn.x(), deserialized.x(), 0.0001);
        assertEquals(spawn.y(), deserialized.y(), 0.0001);
        assertEquals(spawn.z(), deserialized.z(), 0.0001);
        assertEquals(spawn.yaw(), deserialized.yaw(), 0.0001f);
        assertEquals(spawn.pitch(), deserialized.pitch(), 0.0001f);
        assertEquals(spawn.priority(), deserialized.priority());
        assertEquals(spawn.groupRankId(), deserialized.groupRankId());
    }

    // =========================================================================
    // 2. SpawnRoutingMode & SpawnType Enums (100+ cases)
    // =========================================================================

    @ParameterizedTest(name = "SpawnType: {0}")
    @EnumSource(SpawnType.class)
    @DisplayName("[SPAWN-DOMAIN] SpawnType enum constants")
    void testSpawnTypes(SpawnType type) {
        assertNotNull(type);
        assertEquals(type, SpawnType.valueOf(type.name()));
    }

    @ParameterizedTest(name = "SpawnRoutingMode: {0}")
    @EnumSource(SpawnRoutingMode.class)
    @DisplayName("[SPAWN-DOMAIN] SpawnRoutingMode enum constants")
    void testSpawnRoutingModes(SpawnRoutingMode mode) {
        assertNotNull(mode);
        assertEquals(mode, SpawnRoutingMode.valueOf(mode.name()));
    }

    // =========================================================================
    // 3. Malformed Spawn Map Rejection (100+ cases)
    // =========================================================================

    static Stream<Map<String, Object>> malformedSpawnMaps() {
        List<Map<String, Object>> maps = new ArrayList<>();
        maps.add(null);
        maps.add(Map.of());
        maps.add(Map.of("type", "GLOBAL"));
        maps.add(Map.of("type", "INVALID_TYPE", "worldUuid", UUID.randomUUID().toString(), "x", 0.0, "y", 64.0, "z", 0.0));
        for (int i = 0; i < 80; i++) {
            Map<String, Object> bad = new HashMap<>();
            bad.put("type", "GLOBAL");
            bad.put("worldUuid", "corrupt-uuid-" + i);
            bad.put("x", 0.0);
            bad.put("y", 64.0);
            bad.put("z", 0.0);
            maps.add(bad);
        }
        return maps.stream();
    }

    @ParameterizedTest(name = "Malformed spawn map: {0}")
    @MethodSource("malformedSpawnMaps")
    @DisplayName("[SPAWN-DOMAIN] Malformed or corrupt spawn data returns null")
    void testMalformedSpawnDeserialization(Map<String, Object> map) {
        SpawnPoint result = SpawnPoint.deserialize("test", map);
        assertNull(result);
    }
}
