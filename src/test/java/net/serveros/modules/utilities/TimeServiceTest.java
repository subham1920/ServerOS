package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.utilities.service.TimeService;
import org.bukkit.Server;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.*;

class TimeServiceTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private TimeService timeService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        world = mock(World.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.isPrimaryThread()).thenReturn(true);

        timeService = new TimeService(plugin);
    }

    @Test
    @DisplayName("Should normalize ticks correctly within [0, 24000)")
    void testNormalizeTicks() {
        assertEquals(0L, TimeService.normalizeTicks(0L));
        assertEquals(1000L, TimeService.normalizeTicks(1000L));
        assertEquals(1000L, TimeService.normalizeTicks(25000L));
        assertEquals(23000L, TimeService.normalizeTicks(-1000L));
    }

    @Test
    @DisplayName("Should parse TimePresets correctly")
    void testTimePresets() {
        assertEquals(TimeService.TimePreset.DAY, TimeService.TimePreset.fromString("day"));
        assertEquals(TimeService.TimePreset.NIGHT, TimeService.TimePreset.fromString("night"));
        assertEquals(TimeService.TimePreset.NOON, TimeService.TimePreset.fromString("Noon"));
        assertEquals(TimeService.TimePreset.MIDNIGHT, TimeService.TimePreset.fromString("midnight"));
        assertNull(TimeService.TimePreset.fromString("invalid"));
    }

    @Test
    @DisplayName("Should set time on world")
    void testSetTime() {
        timeService.setTime(world, 6000L);
        verify(world).setTime(6000L);
    }

    @Test
    @DisplayName("Should add time to world")
    void testAddTime() {
        when(world.getTime()).thenReturn(5000L);
        timeService.addTime(world, 2000L);
        verify(world).setTime(7000L);
    }
}
