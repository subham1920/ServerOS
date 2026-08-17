package net.serveros.modules.staff.integration;

import net.serveros.core.location.TeleportSafetyStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForwardTeleportSafetyTest {

    @Test
    @DisplayName("Should detect SAFE status as safe")
    void shouldAcceptSafeStatus() {
        TeleportSafetyStatus status = TeleportSafetyStatus.SAFE;
        assertTrue(status.isSafe());
    }

    @Test
    @DisplayName("Should reject UNSAFE_SUFFOCATION, UNSAFE_LAVA, and UNSAFE_VOID")
    void shouldRejectHazardStatuses() {
        assertFalse(TeleportSafetyStatus.UNSAFE_SUFFOCATION.isSafe());
        assertFalse(TeleportSafetyStatus.UNSAFE_LAVA.isSafe());
        assertFalse(TeleportSafetyStatus.UNSAFE_VOID.isSafe());
        assertFalse(TeleportSafetyStatus.WORLD_UNAVAILABLE.isSafe());
    }
}
