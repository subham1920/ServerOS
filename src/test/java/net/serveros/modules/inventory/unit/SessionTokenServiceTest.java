package net.serveros.modules.inventory.unit;

import net.serveros.modules.inventory.service.SessionTokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SessionTokenServiceTest {

    private SessionTokenService tokenService;

    @BeforeEach
    void setUp() {
        tokenService = new SessionTokenService();
    }

    @Test
    @DisplayName("Should initialize version to 1 and increment correctly")
    void shouldTrackAndIncrementVersion() {
        UUID playerUuid = UUID.randomUUID();

        assertEquals(1, tokenService.getSessionVersion(playerUuid));
        assertTrue(tokenService.isValidToken(playerUuid, 1));
        assertFalse(tokenService.isValidToken(playerUuid, 2));

        int newVersion = tokenService.incrementSessionVersion(playerUuid);
        assertEquals(2, newVersion);
        assertEquals(2, tokenService.getSessionVersion(playerUuid));
        assertFalse(tokenService.isValidToken(playerUuid, 1));
        assertTrue(tokenService.isValidToken(playerUuid, 2));
    }

    @Test
    @DisplayName("Should clear session tokens on player removal")
    void shouldClearSession() {
        UUID playerUuid = UUID.randomUUID();
        tokenService.incrementSessionVersion(playerUuid);

        tokenService.clear(playerUuid);
        assertFalse(tokenService.isValidToken(playerUuid, 2));
    }
}
