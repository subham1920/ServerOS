package net.serveros.modules.tpa.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class TpaTeleportSafetyTest {

    private LocationService locationService;
    private World world;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        locationService = new LocationService(plugin);
        world = Mockito.mock(World.class);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);
    }

    @Test
    @DisplayName("Should classify safe destination location correctly")
    void shouldClassifySafeDestination() {
        Location loc = new Location(world, 100.5, 64.0, -200.5);

        Block feet = Mockito.mock(Block.class);
        when(feet.getType()).thenReturn(Material.AIR);
        when(feet.isSolid()).thenReturn(false);

        Block head = Mockito.mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);
        when(head.isSolid()).thenReturn(false);

        Block ground = Mockito.mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(100, 64, -201)).thenReturn(feet);
        when(world.getBlockAt(100, 65, -201)).thenReturn(head);
        when(world.getBlockAt(100, 63, -201)).thenReturn(ground);

        TeleportSafetyStatus status = locationService.checkSafety(loc);
        assertTrue(status.isSafe());
        assertEquals(TeleportSafetyStatus.SAFE, status);
    }

    @Test
    @DisplayName("Should detect lava hazards at destination")
    void shouldDetectLavaHazard() {
        Location loc = new Location(world, 10, 64.0, 10);

        Block feet = Mockito.mock(Block.class);
        when(feet.getType()).thenReturn(Material.LAVA);
        when(feet.isSolid()).thenReturn(false);

        Block head = Mockito.mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);

        Block ground = Mockito.mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        TeleportSafetyStatus status = locationService.checkSafety(loc);
        assertFalse(status.isSafe());
        assertEquals(TeleportSafetyStatus.UNSAFE_LAVA, status);
    }

    @Test
    @DisplayName("Should detect void destination below world boundary")
    void shouldDetectVoidDestination() {
        Location loc = new Location(world, 0, -65.0, 0);

        TeleportSafetyStatus status = locationService.checkSafety(loc);
        assertFalse(status.isSafe());
        assertEquals(TeleportSafetyStatus.UNSAFE_VOID, status);
    }

    @Test
    @DisplayName("Should detect missing or unloaded destination world")
    void shouldDetectWorldUnavailable() {
        Location loc = new Location(null, 10, 64, 10);

        TeleportSafetyStatus status = locationService.checkSafety(loc);
        assertFalse(status.isSafe());
        assertEquals(TeleportSafetyStatus.WORLD_UNAVAILABLE, status);
    }
}
