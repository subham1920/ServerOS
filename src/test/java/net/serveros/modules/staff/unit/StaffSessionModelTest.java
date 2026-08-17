package net.serveros.modules.staff.unit;

import net.serveros.modules.staff.model.StaffModeState;
import net.serveros.modules.staff.model.StaffSession;
import org.bukkit.GameMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StaffSessionModelTest {

    @Test
    @DisplayName("Should serialize and deserialize StaffSession correctly")
    void shouldSerializeAndDeserializeSession() {
        UUID playerUuid = UUID.randomUUID();
        UUID sessionUuid = UUID.randomUUID();
        UUID worldUuid = UUID.randomUUID();
        UUID targetUuid = UUID.randomUUID();

        StaffSession session = new StaffSession(
                playerUuid,
                sessionUuid,
                3,
                1718000000000L,
                "1.0.0",
                StaffModeState.ENABLED,
                new byte[]{1, 2, 3},
                new byte[]{4, 5},
                new byte[]{6},
                GameMode.SURVIVAL,
                worldUuid,
                "world",
                100.5,
                65.0,
                -200.5,
                90.0f,
                0.0f,
                18.5,
                19,
                15.0f,
                0.45f,
                30,
                true,
                false,
                0,
                0.0f,
                true,
                true,
                targetUuid
        );

        Map<String, Object> serialized = session.serialize();
        assertNotNull(serialized);
        assertEquals(playerUuid.toString(), serialized.get("playerUuid"));
        assertEquals(sessionUuid.toString(), serialized.get("sessionUuid"));
        assertEquals(3, serialized.get("snapshotVersion"));

        StaffSession deserialized = StaffSession.deserialize(serialized);
        assertNotNull(deserialized);
        assertEquals(playerUuid, deserialized.playerUuid());
        assertEquals(sessionUuid, deserialized.sessionUuid());
        assertEquals(3, deserialized.snapshotVersion());
        assertEquals(1718000000000L, deserialized.createdTimestamp());
        assertEquals("1.0.0", deserialized.pluginVersion());
        assertEquals(StaffModeState.ENABLED, deserialized.state());
        assertArrayEquals(new byte[]{1, 2, 3}, deserialized.mainInventoryBytes());
        assertArrayEquals(new byte[]{4, 5}, deserialized.armorBytes());
        assertArrayEquals(new byte[]{6}, deserialized.offhandBytes());
        assertEquals(GameMode.SURVIVAL, deserialized.previousGameMode());
        assertEquals(worldUuid, deserialized.previousWorldUuid());
        assertEquals("world", deserialized.previousWorldName());
        assertEquals(100.5, deserialized.previousX());
        assertEquals(65.0, deserialized.previousY());
        assertEquals(-200.5, deserialized.previousZ());
        assertEquals(90.0f, deserialized.previousYaw());
        assertEquals(0.0f, deserialized.previousPitch());
        assertEquals(18.5, deserialized.savedHealth());
        assertEquals(19, deserialized.savedFoodLevel());
        assertEquals(15.0f, deserialized.savedSaturation());
        assertEquals(0.45f, deserialized.savedExp());
        assertEquals(30, deserialized.savedLevel());
        assertTrue(deserialized.allowFlight());
        assertFalse(deserialized.flying());
        assertTrue(deserialized.vanished());
        assertTrue(deserialized.staffChatActive());
        assertEquals(targetUuid, deserialized.spectatingTargetUuid());
    }
}
