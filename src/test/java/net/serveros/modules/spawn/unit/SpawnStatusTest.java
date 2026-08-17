package net.serveros.modules.spawn.unit;

import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.modules.spawn.model.SpawnStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class SpawnStatusTest {

    @Test
    @DisplayName("Should map TeleportSafetyStatus to SpawnStatus correctly")
    void shouldMapSafetyStatus() {
        assertEquals(SpawnStatus.AVAILABLE, SpawnStatus.fromSafetyStatus(TeleportSafetyStatus.SAFE));
        assertEquals(SpawnStatus.WORLD_UNAVAILABLE, SpawnStatus.fromSafetyStatus(TeleportSafetyStatus.WORLD_UNAVAILABLE));
        assertEquals(SpawnStatus.UNSAFE_LAVA, SpawnStatus.fromSafetyStatus(TeleportSafetyStatus.UNSAFE_LAVA));
        assertEquals(SpawnStatus.UNSAFE_FIRE, SpawnStatus.fromSafetyStatus(TeleportSafetyStatus.UNSAFE_FIRE));
        assertEquals(SpawnStatus.UNSAFE_SUFFOCATION, SpawnStatus.fromSafetyStatus(TeleportSafetyStatus.UNSAFE_SUFFOCATION));
        assertEquals(SpawnStatus.UNSAFE_VOID, SpawnStatus.fromSafetyStatus(TeleportSafetyStatus.UNSAFE_VOID));
        assertEquals(SpawnStatus.UNSAFE_LOCATION, SpawnStatus.fromSafetyStatus(TeleportSafetyStatus.UNSAFE_LOCATION));
        assertEquals(SpawnStatus.UNSAFE_LOCATION, SpawnStatus.fromSafetyStatus(null));
    }

    @Test
    @DisplayName("Should verify isTeleportable only returns true for AVAILABLE")
    void shouldVerifyTeleportable() {
        assertTrue(SpawnStatus.AVAILABLE.isTeleportable());
        assertFalse(SpawnStatus.WORLD_UNAVAILABLE.isTeleportable());
        assertFalse(SpawnStatus.UNSAFE_LAVA.isTeleportable());
        assertFalse(SpawnStatus.UNSAFE_FIRE.isTeleportable());
        assertFalse(SpawnStatus.UNSAFE_SUFFOCATION.isTeleportable());
        assertFalse(SpawnStatus.UNSAFE_VOID.isTeleportable());
        assertFalse(SpawnStatus.UNSAFE_LOCATION.isTeleportable());
    }

    @Test
    @DisplayName("Should return valid message keys for all status values")
    void shouldReturnMessageKeys() {
        for (SpawnStatus status : SpawnStatus.values()) {
            assertNotNull(status.getMessageKey());
            assertFalse(status.getMessageKey().isBlank());
        }
    }
}
