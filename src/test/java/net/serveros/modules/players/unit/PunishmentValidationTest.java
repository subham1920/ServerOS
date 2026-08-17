package net.serveros.modules.players.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PunishmentValidationTest {

    private PunishmentService punishmentService;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        StaffAuthorityService authorityService = Mockito.mock(StaffAuthorityService.class);
        punishmentService = new PunishmentService(plugin, authorityService);
    }

    @Test
    @DisplayName("Should parse valid duration strings accurately")
    void shouldParseValidDurations() {
        assertEquals(10_000L, punishmentService.parseDuration("10s"));
        assertEquals(15 * 60 * 1000L, punishmentService.parseDuration("15m"));
        assertEquals(2 * 60 * 60 * 1000L, punishmentService.parseDuration("2h"));
        assertEquals(7 * 24 * 60 * 60 * 1000L, punishmentService.parseDuration("7d"));
        assertEquals(30L * 24 * 60 * 60 * 1000L, punishmentService.parseDuration("30d"));
        assertEquals(-1L, punishmentService.parseDuration("perm"));
        assertEquals(-1L, punishmentService.parseDuration("permanent"));
        assertEquals(-1L, punishmentService.parseDuration("p"));
        assertEquals(-1L, punishmentService.parseDuration("-1"));
    }

    @Test
    @DisplayName("Should return 0 for invalid or malformed duration strings")
    void shouldReturnZeroForInvalidDurations() {
        assertEquals(0L, punishmentService.parseDuration("invalid"));
        assertEquals(0L, punishmentService.parseDuration("10x"));
        assertEquals(0L, punishmentService.parseDuration(""));
        assertEquals(0L, punishmentService.parseDuration(null));
    }
}
