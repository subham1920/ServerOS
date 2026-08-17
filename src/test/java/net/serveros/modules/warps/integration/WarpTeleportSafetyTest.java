package net.serveros.modules.warps.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import net.serveros.modules.warps.model.WarpStatus;
import net.serveros.modules.warps.service.WarpTeleportService;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class WarpTeleportSafetyTest {

    private ServerOSPlugin plugin;
    private LocationService locationService;
    private WarpTeleportService teleportService;
    private Server server;
    private World world;
    private Player player;
    private UUID worldUuid;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        server = Mockito.mock(Server.class);
        world = Mockito.mock(World.class);
        player = Mockito.mock(Player.class);
        PermissionService permissionService = Mockito.mock(PermissionService.class);
        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile warpsConfig = Mockito.mock(ConfigFile.class);

        worldUuid = UUID.randomUUID();
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(configService.getModuleConfig("warps")).thenReturn(warpsConfig);

        locationService = new LocationService(plugin);
        when(plugin.getLocationService()).thenReturn(locationService);

        when(server.getWorld(worldUuid)).thenReturn(world);

        teleportService = new WarpTeleportService(plugin);
    }

    @Test
    @DisplayName("Should classify safe destination location correctly")
    void shouldClassifySafeDestination() {
        Warp warp = new Warp(
                UUID.randomUUID(), UUID.randomUUID(), "Console", "Spawn", "", Material.BEACON,
                worldUuid, "world", 100.5, 64.0, -200.5, 0f, 0f,
                1000L, 1000L, WarpAccessType.PUBLIC, null
        );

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

        WarpStatus status = teleportService.evaluateWarpStatus(player, warp);
        assertTrue(status.isTeleportable());
        assertEquals(WarpStatus.AVAILABLE, status);
    }

    @Test
    @DisplayName("Should detect missing or unloaded world and mark WORLD_UNAVAILABLE")
    void shouldDetectMissingWorld() {
        UUID unknownWorldUuid = UUID.randomUUID();
        when(server.getWorld(unknownWorldUuid)).thenReturn(null);

        Warp warp = new Warp(
                UUID.randomUUID(), UUID.randomUUID(), "Console", "OldSpawn", "", Material.BEACON,
                unknownWorldUuid, "deleted_world", 100.5, 64.0, -200.5, 0f, 0f,
                1000L, 1000L, WarpAccessType.PUBLIC, null
        );

        WarpStatus status = teleportService.evaluateWarpStatus(player, warp);
        assertFalse(status.isTeleportable());
        assertEquals(WarpStatus.WORLD_UNAVAILABLE, status);
    }

    @Test
    @DisplayName("Should detect lava at destination")
    void shouldDetectLavaHazard() {
        Warp warp = new Warp(
                UUID.randomUUID(), UUID.randomUUID(), "Console", "Nether", "", Material.FIRE_CHARGE,
                worldUuid, "world", 10.0, 64.0, 10.0, 0f, 0f,
                1000L, 1000L, WarpAccessType.PUBLIC, null
        );

        Block feet = Mockito.mock(Block.class);
        when(feet.getType()).thenReturn(Material.LAVA);
        when(feet.isSolid()).thenReturn(false);

        Block head = Mockito.mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);

        Block ground = Mockito.mock(Block.class);
        when(ground.getType()).thenReturn(Material.NETHERRACK);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        WarpStatus status = teleportService.evaluateWarpStatus(player, warp);
        assertFalse(status.isTeleportable());
        assertEquals(WarpStatus.UNSAFE_LAVA, status);
    }
}
