package net.serveros.modules.spawn.unit;

import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SpawnModelTest {

    @Test
    @DisplayName("Should serialize and deserialize SpawnPoint accurately")
    void shouldSerializeAndDeserializeSpawnPoint() {
        UUID worldUuid = UUID.randomUUID();
        UUID creatorUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();

        SpawnPoint point = new SpawnPoint(
                "global",
                SpawnType.GLOBAL,
                worldUuid,
                "world",
                100.5,
                65.0,
                -200.5,
                180.0f,
                -10.0f,
                creatorUuid,
                "Admin",
                now,
                now,
                0,
                ""
        );

        assertEquals("global", point.id());
        assertEquals(SpawnType.GLOBAL, point.type());
        assertEquals(worldUuid, point.worldUuid());
        assertEquals("world", point.worldName());
        assertEquals(100.5, point.x(), 0.001);
        assertEquals(65.0, point.y(), 0.001);
        assertEquals(-200.5, point.z(), 0.001);
        assertEquals(180.0f, point.yaw(), 0.001f);
        assertEquals(-10.0f, point.pitch(), 0.001f);
        assertEquals("Admin", point.creatorName());

        Map<String, Object> serialized = point.serialize();
        assertNotNull(serialized);
        assertEquals("global", serialized.get("id"));
        assertEquals("GLOBAL", serialized.get("type"));
        assertEquals(worldUuid.toString(), serialized.get("world-uuid"));
        assertEquals("world", serialized.get("world-name"));

        SpawnPoint deserialized = SpawnPoint.deserialize("global", serialized);
        assertNotNull(deserialized);
        assertEquals(point.id(), deserialized.id());
        assertEquals(point.type(), deserialized.type());
        assertEquals(point.worldUuid(), deserialized.worldUuid());
        assertEquals(point.worldName(), deserialized.worldName());
        assertEquals(point.x(), deserialized.x(), 0.001);
        assertEquals(point.y(), deserialized.y(), 0.001);
        assertEquals(point.z(), deserialized.z(), 0.001);
        assertEquals(point.yaw(), deserialized.yaw(), 0.001f);
        assertEquals(point.pitch(), deserialized.pitch(), 0.001f);
        assertEquals(point.creatorUuid(), deserialized.creatorUuid());
        assertEquals(point.creatorName(), deserialized.creatorName());
        assertEquals(point.priority(), deserialized.priority());
        assertEquals(point.groupRankId(), deserialized.groupRankId());
    }

    @Test
    @DisplayName("Should serialize and deserialize group rank spawn accurately")
    void shouldSerializeAndDeserializeGroupSpawn() {
        UUID worldUuid = UUID.randomUUID();
        UUID creatorUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();

        SpawnPoint groupPoint = new SpawnPoint(
                "group_vip",
                SpawnType.GROUP,
                worldUuid,
                "world",
                50.0, 70.0, 50.0, 90.0f, 0.0f,
                creatorUuid, "Console",
                now, now,
                150,
                "vip"
        );

        Map<String, Object> map = groupPoint.serialize();
        SpawnPoint restored = SpawnPoint.deserialize("group_vip", map);

        assertNotNull(restored);
        assertEquals("vip", restored.groupRankId());
        assertEquals(150, restored.priority());
        assertEquals(SpawnType.GROUP, restored.type());
    }
}
