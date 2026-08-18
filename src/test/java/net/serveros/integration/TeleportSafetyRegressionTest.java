package net.serveros.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeStatus;
import net.serveros.modules.homes.service.HomeTeleportService;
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

class TeleportSafetyRegressionTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private LocationService locationService;
    private HomeTeleportService homeTeleportService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        world = mock(World.class);

        when(plugin.getServer()).thenReturn(server);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);

        locationService = new LocationService(plugin);
        when(plugin.getLocationService()).thenReturn(locationService);

        homeTeleportService = new HomeTeleportService(plugin);
    }

    @Test
    @DisplayName("Safe location is classified as SAFE by both LocationService and HomeTeleportService")
    void testSafeLocationParity() {
        UUID worldUuid = UUID.randomUUID();
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(world.getName()).thenReturn("world");

        Block feet = mock(Block.class);
        when(feet.getType()).thenReturn(Material.AIR);
        when(feet.isSolid()).thenReturn(false);

        Block head = mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);
        when(head.isSolid()).thenReturn(false);

        Block ground = mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        Location loc = new Location(world, 10.5, 64.0, 10.5);
        Home home = new Home(UUID.randomUUID(), "base", worldUuid, "world", 10.5, 64.0, 10.5, 0f, 0f, System.currentTimeMillis());

        assertEquals(TeleportSafetyStatus.SAFE, locationService.checkSafety(loc));
        assertEquals(HomeStatus.SAFE, homeTeleportService.checkDestinationSafety(home));
    }

    @Test
    @DisplayName("Void location is classified as UNSAFE_VOID by both services")
    void testVoidLocationParity() {
        UUID worldUuid = UUID.randomUUID();
        when(server.getWorld(worldUuid)).thenReturn(world);

        Location loc = new Location(world, 10.5, -70.0, 10.5);
        Home home = new Home(UUID.randomUUID(), "void", worldUuid, "world", 10.5, -70.0, 10.5, 0f, 0f, System.currentTimeMillis());

        assertEquals(TeleportSafetyStatus.UNSAFE_VOID, locationService.checkSafety(loc));
        assertEquals(HomeStatus.UNSAFE_VOID, homeTeleportService.checkDestinationSafety(home));
    }

    @Test
    @DisplayName("Lava location is classified as UNSAFE_LAVA by both services")
    void testLavaLocationParity() {
        UUID worldUuid = UUID.randomUUID();
        when(server.getWorld(worldUuid)).thenReturn(world);

        Block feet = mock(Block.class);
        when(feet.getType()).thenReturn(Material.LAVA);

        Block head = mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);

        Block ground = mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(0, 10, 0)).thenReturn(feet);
        when(world.getBlockAt(0, 11, 0)).thenReturn(head);
        when(world.getBlockAt(0, 9, 0)).thenReturn(ground);

        Location loc = new Location(world, 0.5, 10.0, 0.5);
        Home home = new Home(UUID.randomUUID(), "lava", worldUuid, "world", 0.5, 10.0, 0.5, 0f, 0f, System.currentTimeMillis());

        assertEquals(TeleportSafetyStatus.UNSAFE_LAVA, locationService.checkSafety(loc));
        assertEquals(HomeStatus.UNSAFE_LAVA, homeTeleportService.checkDestinationSafety(home));
    }

    @Test
    @DisplayName("Missing world returns WORLD_UNAVAILABLE for both services")
    void testMissingWorldParity() {
        UUID worldUuid = UUID.randomUUID();
        when(server.getWorld(worldUuid)).thenReturn(null);

        Location loc = new Location(null, 0.0, 64.0, 0.0);
        Home home = new Home(UUID.randomUUID(), "noworld", worldUuid, "world", 0.0, 64.0, 0.0, 0f, 0f, System.currentTimeMillis());

        assertEquals(TeleportSafetyStatus.WORLD_UNAVAILABLE, locationService.checkSafety(loc));
        assertEquals(HomeStatus.WORLD_UNAVAILABLE, homeTeleportService.checkDestinationSafety(home));
    }
}
