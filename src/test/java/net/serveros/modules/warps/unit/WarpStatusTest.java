package net.serveros.modules.warps.unit;

import net.serveros.modules.warps.model.WarpStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WarpStatusTest {

    @Test
    @DisplayName("Should return valid message keys for all states")
    void shouldReturnValidMessageKeys() {
        for (WarpStatus status : WarpStatus.values()) {
            assertNotNull(status.getMessageKey(), "Message key should not be null for " + status);
            assertFalse(status.getMessageKey().isBlank(), "Message key should not be blank for " + status);
        }
    }

    @Test
    @DisplayName("Should correctly classify teleportable states")
    void shouldClassifyTeleportable() {
        assertTrue(WarpStatus.AVAILABLE.isTeleportable());
        assertFalse(WarpStatus.WORLD_UNAVAILABLE.isTeleportable());
        assertFalse(WarpStatus.UNSAFE_LAVA.isTeleportable());
        assertFalse(WarpStatus.UNSAFE_FIRE.isTeleportable());
        assertFalse(WarpStatus.UNSAFE_SUFFOCATION.isTeleportable());
        assertFalse(WarpStatus.UNSAFE_VOID.isTeleportable());
        assertFalse(WarpStatus.UNSAFE_LOCATION.isTeleportable());
        assertFalse(WarpStatus.NO_PERMISSION.isTeleportable());
    }
}
