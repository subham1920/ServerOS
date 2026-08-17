package net.serveros.modules.homes.unit;

import net.serveros.modules.homes.model.Home;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class HomeModelTest {

    @Test
    @DisplayName("Should serialize and deserialize Home model correctly")
    void testSerializationRoundtrip() {
        UUID owner = UUID.randomUUID();
        UUID worldUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();

        Home original = new Home(
                owner,
                "Nether Base 1",
                worldUuid,
                "world_nether",
                123.456,
                64.0,
                -789.012,
                90.5f,
                -15.0f,
                now
        );

        Map<String, Object> map = original.serialize();
        assertThat(map).isNotNull();
        assertThat(map.get("name")).isEqualTo("Nether Base 1");
        assertThat(map.get("worldUuid")).isEqualTo(worldUuid.toString());
        assertThat(map.get("worldName")).isEqualTo("world_nether");
        assertThat(((Number) map.get("x")).doubleValue()).isEqualTo(123.456);

        Home deserialized = Home.deserialize(owner, map);
        assertThat(deserialized).isNotNull();
        assertThat(deserialized.ownerUuid()).isEqualTo(owner);
        assertThat(deserialized.name()).isEqualTo("Nether Base 1");
        assertThat(deserialized.worldUuid()).isEqualTo(worldUuid);
        assertThat(deserialized.worldName()).isEqualTo("world_nether");
        assertThat(deserialized.x()).isEqualTo(123.456);
        assertThat(deserialized.y()).isEqualTo(64.0);
        assertThat(deserialized.z()).isEqualTo(-789.012);
        assertThat(deserialized.yaw()).isEqualTo(90.5f);
        assertThat(deserialized.pitch()).isEqualTo(-15.0f);
        assertThat(deserialized.createdAt()).isEqualTo(now);
    }

    @Test
    @DisplayName("Normalized name should be lowercase trimmed")
    void testNormalizedName() {
        UUID owner = UUID.randomUUID();
        UUID world = UUID.randomUUID();

        Home home = new Home(owner, "  My Awesome Home!  ", world, "world", 0, 64, 0, 0, 0, 0);
        assertThat(home.getNormalizedName()).isEqualTo("my awesome home!");
        assertThat(home.name()).isEqualTo("  My Awesome Home!  ");
    }

    @Test
    @DisplayName("Deserialization should fail safely on corrupted or invalid coordinates")
    void testCorruptedData() {
        UUID owner = UUID.randomUUID();

        assertThat(Home.deserialize(owner, null)).isNull();
        assertThat(Home.deserialize(null, Map.of("name", "Home"))).isNull();

        Map<String, Object> invalidCoords = Map.of(
                "name", "BadHome",
                "worldUuid", UUID.randomUUID().toString(),
                "x", Double.NaN,
                "y", 64.0,
                "z", 0.0
        );
        assertThat(Home.deserialize(owner, invalidCoords)).isNull();

        Map<String, Object> invalidUuid = Map.of(
                "name", "BadUuidHome",
                "worldUuid", "not-a-uuid",
                "x", 10.0,
                "y", 64.0,
                "z", 0.0
        );
        assertThat(Home.deserialize(owner, invalidUuid)).isNull();
    }
}
