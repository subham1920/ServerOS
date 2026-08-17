package net.serveros.modules.utilities;

import net.serveros.modules.utilities.model.ServerUtilityConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerUtilityConfigTest {

    @Test
    @DisplayName("Should return valid default configuration")
    void testDefaults() {
        ServerUtilityConfig config = ServerUtilityConfig.defaults();
        assertTrue(config.enabled());
        assertEquals(600, config.defaultWeatherDurationSeconds());
        assertTrue(config.notifyWorldOnChange());
        assertEquals("BLOCK_NOTE_BLOCK_CHIME", config.broadcastSound());
        assertTrue(config.broadcastPlaySound());
        assertFalse(config.maintenanceKickMessage().isEmpty());
        assertTrue(config.maintenancePersistAcrossRestart());
        assertEquals(60, config.defaultRestartDelaySeconds());
        assertFalse(config.countdownBroadcastIntervals().isEmpty());
        assertEquals(5, config.cheapDiagnosticsCacheSeconds());
        assertEquals(60, config.expensiveDiagnosticsCacheSeconds());
    }
}
