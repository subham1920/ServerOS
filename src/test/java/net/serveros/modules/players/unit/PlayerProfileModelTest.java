package net.serveros.modules.players.unit;

import net.serveros.modules.players.profile.model.PlayerProfile;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PlayerProfileModelTest {

    @Test
    @DisplayName("Should serialize and deserialize PlayerProfile correctly")
    void shouldSerializeAndDeserializeProfile() {
        UUID uuid = UUID.randomUUID();
        long now = System.currentTimeMillis();

        PlayerProfile profile = new PlayerProfile(
                uuid,
                "PlayerOne",
                "192.168.1.100",
                now - 86400000L,
                now,
                3600000L,
                true,
                false
        );

        Map<String, Object> serialized = profile.serialize();
        assertNotNull(serialized);
        assertEquals("PlayerOne", serialized.get("username"));
        assertEquals("192.168.1.100", serialized.get("lastIp"));
        assertTrue((Boolean) serialized.get("godMode"));

        PlayerProfile deserialized = PlayerProfile.deserialize(serialized);
        assertNotNull(deserialized);
        assertEquals(profile.uuid(), deserialized.uuid());
        assertEquals(profile.username(), deserialized.username());
        assertEquals(profile.lastIp(), deserialized.lastIp());
        assertEquals(profile.playTimeMillis(), deserialized.playTimeMillis());
        assertTrue(deserialized.godMode());
        assertFalse(deserialized.flyMode());
    }

    @Test
    @DisplayName("Should update playtime immutably")
    void shouldUpdatePlaytimeImmutably() {
        UUID uuid = UUID.randomUUID();
        PlayerProfile profile = PlayerProfile.createNew(uuid, "PlayerOne", "127.0.0.1");
        assertEquals(0L, profile.playTimeMillis());

        PlayerProfile updated = profile.withPlaytime(5000L);
        assertEquals(5000L, updated.playTimeMillis());
        assertEquals(0L, profile.playTimeMillis());
    }
}
