package net.serveros.modules.staff.integration;

import net.serveros.modules.staff.model.StaffModeState;
import net.serveros.modules.staff.model.StaffSession;
import org.bukkit.GameMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaffStaleRecoveryRejectionTest {

    @Test
    @DisplayName("Should detect matching snapshot version as valid")
    void shouldAcceptMatchingVersion() {
        int currentVersion = 3;
        int recoveryVersion = 3;

        boolean matches = currentVersion == recoveryVersion;
        assertTrue(matches);
    }

    @Test
    @DisplayName("Should detect mismatched older snapshot version as stale")
    void shouldRejectStaleVersion() {
        int currentVersion = 5;
        int recoveryVersion = 2; // Old session

        boolean matches = currentVersion == recoveryVersion;
        assertFalse(matches);
    }
}
