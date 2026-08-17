package net.serveros.modules.spawn.integration;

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

class SpawnTeleportSafetyTest {

    private ServerOSPlugin plugin;
    private LocationService locationService;
    private World world;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.locationService = new LocationService(plugin);
        this.world = Mockito.mock(World.class);

        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);
    }

    @Test
    @DisplayName("Should detect void destination below minimum world height")
    void testVoidDestination() {
        Location voidLoc = new Location(world, 0, -65, 0);
        assertEquals(TeleportSafetyStatus.UNSAFE_VOID, locationService.checkSafety(voidLoc));
    }

    @Test
    @DisplayName("Should detect missing or unloaded world")
    void testMissingWorld() {
        Location missingWorldLoc = new Location(null, 0, 64, 0);
        assertEquals(TeleportSafetyStatus.WORLD_UNAVAILABLE, locationService.checkSafety(missingWorldLoc));
    }

    @Test
    @DisplayName("Should detect lava hazards at feet or head")
    void testLavaHazard() {
        Location loc = new Location(world, 10, 64, 10);
        Block feet = Mockito.mock(Block.class);
        Block head = Mockito.mock(Block.class);
        Block ground = Mockito.mock(Block.class);

        when(feet.getType()).thenReturn(Material.LAVA);
        when(head.getType()).thenReturn(Material.AIR);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        assertEquals(TeleportSafetyStatus.UNSAFE_LAVA, locationService.checkSafety(loc));
    }

    @Test
    @DisplayName("Should classify safe location correctly")
    void testSafeLocation() {
        Location loc = new Location(world, 10, 64, 10);
        Block feet = Mockito.mock(Block.class);
        Block head = Mockito.mock(Block.class);
        Block ground = Mockito.mock(Block.class);

        when(feet.getType()).thenReturn(Material.AIR);
        when(feet.isSolid()).thenReturn(false);
        when(head.getType()).thenReturn(Material.AIR);
        when(head.isSolid()).thenReturn(false);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        assertEquals(TeleportSafetyStatus.SAFE, locationService.checkSafety(loc));
        assertTrue(locationService.isSafeLocation(loc));
    }
}
