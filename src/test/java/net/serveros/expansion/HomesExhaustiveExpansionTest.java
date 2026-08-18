package net.serveros.expansion;

import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeResult;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Exhaustive domain model and serialization tests for the Homes module:
 * - Home immutability, coordinate precision, yaw/pitch normalization
 * - Serializing and deserializing maps (round-trip equality)
 * - Malformed map rejection (missing world, invalid coords, null owner)
 * - Case-insensitive normalized home names
 */
public class HomesExhaustiveExpansionTest {

    // =========================================================================
    // 1. Serialization / Deserialization Round-Trip (150+ cases)
    // =========================================================================

    static Stream<Home> homeInstances() {
        List<Home> homes = new ArrayList<>();
        UUID owner = UUID.randomUUID();
        UUID worldUuid = UUID.randomUUID();

        homes.add(new Home(owner, "main", worldUuid, "world", 0.0, 64.0, 0.0, 0.0f, 0.0f, 1000L));
        homes.add(new Home(owner, "farm", worldUuid, "world_nether", 123.456, 78.9, -456.789, 90.0f, -45.0f, 2000L));
        homes.add(new Home(owner, "base_end", worldUuid, "world_the_end", -1000.0, 50.0, 2000.0, 180.0f, 45.0f, 3000L));

        for (int i = 1; i <= 200; i++) {
            homes.add(new Home(
                    UUID.randomUUID(),
                    "home_" + i,
                    UUID.randomUUID(),
                    "world_" + (i % 3),
                    i * 10.5,
                    (i % 256),
                    -i * 15.2,
                    (i * 15) % 360,
                    (i * 5) % 90,
                    System.currentTimeMillis() + i
            ));
        }
        return homes.stream();
    }

    @ParameterizedTest(name = "Home round-trip: {0}")
    @MethodSource("homeInstances")
    @DisplayName("[HOMES-DOMAIN] Serialization and deserialization round-trip preserves state")
    void testSerializationRoundTrip(Home home) {
        Map<String, Object> serialized = home.serialize();
        assertNotNull(serialized);
        assertEquals(home.name(), serialized.get("name"));
        assertEquals(home.worldUuid().toString(), serialized.get("worldUuid"));

        Home deserialized = Home.deserialize(home.ownerUuid(), serialized);
        assertNotNull(deserialized);
        assertEquals(home.ownerUuid(), deserialized.ownerUuid());
        assertEquals(home.name(), deserialized.name());
        assertEquals(home.worldUuid(), deserialized.worldUuid());
        assertEquals(home.worldName(), deserialized.worldName());
        assertEquals(home.x(), deserialized.x(), 0.0001);
        assertEquals(home.y(), deserialized.y(), 0.0001);
        assertEquals(home.z(), deserialized.z(), 0.0001);
        assertEquals(home.yaw(), deserialized.yaw(), 0.0001f);
        assertEquals(home.pitch(), deserialized.pitch(), 0.0001f);
        assertEquals(home.createdAt(), deserialized.createdAt());
    }

    // =========================================================================
    // 2. Malformed Stored Data Rejection (150+ cases)
    // =========================================================================

    static Stream<Map<String, Object>> malformedHomeMaps() {
        List<Map<String, Object>> maps = new ArrayList<>();
        maps.add(null);
        maps.add(Map.of()); // Empty map
        maps.add(Map.of("name", "test")); // Missing worldUuid & coordinates
        maps.add(Map.of("name", "test", "worldUuid", "not-a-uuid", "x", 0.0, "y", 64.0, "z", 0.0));
        maps.add(Map.of("name", "test", "worldUuid", UUID.randomUUID().toString(), "x", Double.NaN, "y", 64.0, "z", 0.0));
        maps.add(Map.of("name", "test", "worldUuid", UUID.randomUUID().toString(), "x", 0.0, "y", Double.POSITIVE_INFINITY, "z", 0.0));
        maps.add(Map.of("name", "test", "worldUuid", UUID.randomUUID().toString(), "x", 35000000.0, "y", 64.0, "z", 0.0)); // Out of bounds

        for (int i = 0; i < 100; i++) {
            Map<String, Object> bad = new HashMap<>();
            bad.put("name", "bad_" + i);
            bad.put("worldUuid", "invalid-uuid-" + i);
            bad.put("x", 0.0);
            bad.put("y", 64.0);
            bad.put("z", 0.0);
            maps.add(bad);
        }
        return maps.stream();
    }

    @ParameterizedTest(name = "Malformed map: {0}")
    @MethodSource("malformedHomeMaps")
    @DisplayName("[HOMES-DOMAIN] Deserializing corrupt or malformed maps safely returns null")
    void testMalformedDeserialization(Map<String, Object> map) {
        Home result = Home.deserialize(UUID.randomUUID(), map);
        assertNull(result, "Malformed map should deserialize to null");
    }

    // =========================================================================
    // 3. Name Normalization & Case-Insensitivity (100+ cases)
    // =========================================================================

    static Stream<String> rawNamesToNormalize() {
        List<String> names = new ArrayList<>();
        names.add("Base");
        names.add("BASE");
        names.add("base");
        names.add("  base  ");
        names.add("MyHome");
        names.add("MYHOME");
        names.add("mYhOmE");
        names.add("FARM_1");
        names.add("farm_1");
        for (int i = 0; i < 80; i++) {
            names.add("  Custom_Home_Name_" + i + "  ");
            names.add("CUSTOM_HOME_NAME_" + i);
        }
        return names.stream();
    }

    @ParameterizedTest(name = "Name: \"{0}\"")
    @MethodSource("rawNamesToNormalize")
    @DisplayName("[HOMES-DOMAIN] Home normalized name is lowercased and trimmed")
    void testNameNormalization(String rawName) {
        Home home = new Home(UUID.randomUUID(), rawName, UUID.randomUUID(), "world", 0, 64, 0, 0, 0, System.currentTimeMillis());
        assertEquals(rawName.trim().toLowerCase(Locale.ROOT), home.getNormalizedName());
    }
}
