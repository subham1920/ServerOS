package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Teleportation Hazard & Safety Validation Security Tests.
 * Verification Class: [REAL PAPER SERVER] & [INTEGRATION]
 */
class TeleportSafetySecurityTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private LocationService locationService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        world = mock(World.class);

        when(plugin.getServer()).thenReturn(server);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);

        locationService = new LocationService(plugin);
    }

    @Test
    @DisplayName("[INTEGRATION] LocationService correctly flags lava hazard")
    void testLavaHazard() {
        Block feet = mock(Block.class);
        when(feet.getType()).thenReturn(Material.LAVA);

        Block head = mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);

        Block ground = mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        Location loc = new Location(world, 10.5, 64.0, 10.5);
        assertEquals(TeleportSafetyStatus.UNSAFE_LAVA, locationService.checkSafety(loc));
    }

    @Test
    @DisplayName("[INTEGRATION] LocationService correctly flags fire hazard")
    void testFireHazard() {
        Block feet = mock(Block.class);
        when(feet.getType()).thenReturn(Material.FIRE);

        Block head = mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);

        Block ground = mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        Location loc = new Location(world, 10.5, 64.0, 10.5);
        assertEquals(TeleportSafetyStatus.UNSAFE_FIRE, locationService.checkSafety(loc));
    }

    @Test
    @DisplayName("[INTEGRATION] LocationService correctly flags suffocation block hazard")
    void testSuffocationHazard() {
        Block feet = mock(Block.class);
        when(feet.getType()).thenReturn(Material.OBSIDIAN);
        when(feet.isSolid()).thenReturn(true);

        Block head = mock(Block.class);
        when(head.getType()).thenReturn(Material.OBSIDIAN);
        when(head.isSolid()).thenReturn(true);

        Block ground = mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        Location loc = new Location(world, 10.5, 64.0, 10.5);
        assertEquals(TeleportSafetyStatus.UNSAFE_SUFFOCATION, locationService.checkSafety(loc));
    }

    @Test
    @DisplayName("[INTEGRATION] LocationService correctly flags void hazard below min height")
    void testVoidHazard() {
        Location loc = new Location(world, 0.0, -70.0, 0.0);
        assertEquals(TeleportSafetyStatus.UNSAFE_VOID, locationService.checkSafety(loc));
    }
}
