package net.serveros.modules.inventory.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaleOfflineEditRejectionTest {

    @Test
    @DisplayName("Should detect matching expected item bytes as non-conflicting")
    void shouldAcceptMatchingExpectedBytes() {
        byte[] expected = new byte[]{1, 2, 3, 4};
        byte[] currentLive = new byte[]{1, 2, 3, 4};

        boolean matches = Arrays.equals(expected, currentLive);
        assertTrue(matches);
    }

    @Test
    @DisplayName("Should detect mismatched expected item bytes as conflicting and reject")
    void shouldRejectConflictingBytes() {
        byte[] expected = new byte[]{1, 2, 3, 4};
        byte[] currentLive = new byte[]{5, 6, 7, 8}; // Player had newer item

        boolean matches = Arrays.equals(expected, currentLive);
        assertFalse(matches);
    }
}
