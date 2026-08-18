package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.core.util.ValidationUtils;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Input Boundary Fuzzing Security Tests.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class InputFuzzingSecurityTest {

    @Test
    @DisplayName("[AUTOMATED] Player name validation rejects malformed, unicode, and exploit names")
    void testPlayerNameFuzzing() {
        assertFalse(ValidationUtils.isValidPlayerName(""));
        assertFalse(ValidationUtils.isValidPlayerName(null));
        assertFalse(ValidationUtils.isValidPlayerName("TooLongPlayerNameExceeding16Chars"));
        assertFalse(ValidationUtils.isValidPlayerName("Player Name With Spaces"));
        assertFalse(ValidationUtils.isValidPlayerName("Player!@#$%^&*()"));
        assertFalse(ValidationUtils.isValidPlayerName("Player\nNewline"));
        assertFalse(ValidationUtils.isValidPlayerName("Player\0NullByte"));
        assertFalse(ValidationUtils.isValidPlayerName("😀EmojiPlayer"));
        assertFalse(ValidationUtils.isValidPlayerName("§4ColorCodePlayer"));

        assertTrue(ValidationUtils.isValidPlayerName("ValidPlayer_123"));
        assertTrue(ValidationUtils.isValidPlayerName("notch"));
    }

    @Test
    @DisplayName("[AUTOMATED] World coordinate validation handles NaN, Infinity, and extreme boundaries")
    void testCoordinateBoundaryFuzzing() {
        assertFalse(ValidationUtils.isValidCoordinates(Double.NaN, 64.0, 0.0));
        assertFalse(ValidationUtils.isValidCoordinates(0.0, Double.POSITIVE_INFINITY, 0.0));
        assertFalse(ValidationUtils.isValidCoordinates(0.0, 64.0, Double.NEGATIVE_INFINITY));
        assertFalse(ValidationUtils.isValidCoordinates(30_000_001.0, 64.0, 0.0));
        assertFalse(ValidationUtils.isValidCoordinates(0.0, 64.0, -30_000_001.0));
        assertFalse(ValidationUtils.isValidCoordinates(0.0, 3000.0, 0.0));

        assertTrue(ValidationUtils.isValidCoordinates(0.0, 64.0, 0.0));
        assertTrue(ValidationUtils.isValidCoordinates(29_999_999.0, 100.0, -29_999_999.0));
    }

    @Test
    @DisplayName("[AUTOMATED] Punishment duration parsing safely parses and rejects extreme/malformed duration tokens")
    void testDurationFuzzing() {
        ServerOSPlugin plugin = mock(ServerOSPlugin.class);
        StaffAuthorityService staffAuth = mock(StaffAuthorityService.class);
        StorageService storage = mock(StorageService.class);
        when(plugin.getStorageService()).thenReturn(storage);

        PunishmentService punishmentService = new PunishmentService(plugin, staffAuth);

        assertEquals(3600_000L, punishmentService.parseDuration("1h"));
        assertEquals(86400_000L, punishmentService.parseDuration("1d"));
        assertEquals(60_000L, punishmentService.parseDuration("1m"));
        assertEquals(10_000L, punishmentService.parseDuration("10s"));
        assertEquals(-1L, punishmentService.parseDuration("perm"));
        assertEquals(-1L, punishmentService.parseDuration("forever"));

        // Malformed returns 0 safely without throwing exceptions
        assertEquals(0L, punishmentService.parseDuration("invalid"));
        assertEquals(0L, punishmentService.parseDuration(""));
        assertEquals(0L, punishmentService.parseDuration(null));
    }
}
