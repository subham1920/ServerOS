package net.serveros.modules.homes.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeStatus;
import net.serveros.modules.homes.service.HomeTeleportService;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class HomeSafetyValidationTest {

    private ServerOSPlugin plugin;
    private Server server;
    private HomeTeleportService teleportService;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        server = Mockito.mock(Server.class);
        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(configService.getModuleConfig("homes")).thenReturn(config);
        when(config.getInt("homes.teleport-delay-seconds", 5)).thenReturn(5);
        when(config.getBoolean("homes.cancel-on-movement", true)).thenReturn(true);
        when(config.getDouble("homes.movement-threshold", 0.1)).thenReturn(0.1);

        teleportService = new HomeTeleportService(plugin);
    }

    @Test
    @DisplayName("Should detect missing or unloaded world")
    void testMissingWorld() {
        UUID worldUuid = UUID.randomUUID();
        when(server.getWorld(worldUuid)).thenReturn(null);

        Home home = new Home(UUID.randomUUID(), "Home", worldUuid, "world", 0, 64, 0, 0, 0, 0);
        assertThat(teleportService.checkDestinationSafety(home)).isEqualTo(HomeStatus.WORLD_UNAVAILABLE);
    }

    @Test
    @DisplayName("Should detect void destination below world minimum height")
    void testVoidDestination() {
        UUID worldUuid = UUID.randomUUID();
        World world = Mockito.mock(World.class);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);
        when(server.getWorld(worldUuid)).thenReturn(world);

        Home home = new Home(UUID.randomUUID(), "Home", worldUuid, "world", 0, -65, 0, 0, 0, 0);
        assertThat(teleportService.checkDestinationSafety(home)).isEqualTo(HomeStatus.UNSAFE_VOID);
    }

    @Test
    @DisplayName("Should detect lava at destination")
    void testLavaDestination() {
        UUID worldUuid = UUID.randomUUID();
        World world = Mockito.mock(World.class);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);
        when(server.getWorld(worldUuid)).thenReturn(world);

        Block feet = Mockito.mock(Block.class);
        when(feet.getType()).thenReturn(Material.LAVA);
        when(feet.isSolid()).thenReturn(false);

        Block head = Mockito.mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);
        when(head.isSolid()).thenReturn(false);

        Block ground = Mockito.mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(0, 64, 0)).thenReturn(feet);
        when(world.getBlockAt(0, 65, 0)).thenReturn(head);
        when(world.getBlockAt(0, 63, 0)).thenReturn(ground);

        Home home = new Home(UUID.randomUUID(), "Home", worldUuid, "world", 0.5, 64.0, 0.5, 0, 0, 0);
        assertThat(teleportService.checkDestinationSafety(home)).isEqualTo(HomeStatus.UNSAFE_LAVA);
    }

    @Test
    @DisplayName("Should detect suffocation inside solid blocks")
    void testSuffocationDestination() {
        UUID worldUuid = UUID.randomUUID();
        World world = Mockito.mock(World.class);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);
        when(server.getWorld(worldUuid)).thenReturn(world);

        Block feet = Mockito.mock(Block.class);
        when(feet.getType()).thenReturn(Material.STONE);
        when(feet.isSolid()).thenReturn(true);

        Block head = Mockito.mock(Block.class);
        when(head.getType()).thenReturn(Material.STONE);
        when(head.isSolid()).thenReturn(true);

        Block ground = Mockito.mock(Block.class);
        when(ground.getType()).thenReturn(Material.STONE);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(10, 64, 10)).thenReturn(feet);
        when(world.getBlockAt(10, 65, 10)).thenReturn(head);
        when(world.getBlockAt(10, 63, 10)).thenReturn(ground);

        Home home = new Home(UUID.randomUUID(), "Home", worldUuid, "world", 10.0, 64.0, 10.0, 0, 0, 0);
        assertThat(teleportService.checkDestinationSafety(home)).isEqualTo(HomeStatus.UNSAFE_SUFFOCATION);
    }

    @Test
    @DisplayName("Should classify safe location correctly")
    void testSafeDestination() {
        UUID worldUuid = UUID.randomUUID();
        World world = Mockito.mock(World.class);
        when(world.getMinHeight()).thenReturn(-64);
        when(world.getMaxHeight()).thenReturn(320);
        when(server.getWorld(worldUuid)).thenReturn(world);

        Block feet = Mockito.mock(Block.class);
        when(feet.getType()).thenReturn(Material.AIR);
        when(feet.isSolid()).thenReturn(false);

        Block head = Mockito.mock(Block.class);
        when(head.getType()).thenReturn(Material.AIR);
        when(head.isSolid()).thenReturn(false);

        Block ground = Mockito.mock(Block.class);
        when(ground.getType()).thenReturn(Material.GRASS_BLOCK);
        when(ground.isSolid()).thenReturn(true);

        when(world.getBlockAt(0, 64, 0)).thenReturn(feet);
        when(world.getBlockAt(0, 65, 0)).thenReturn(head);
        when(world.getBlockAt(0, 63, 0)).thenReturn(ground);

        Home home = new Home(UUID.randomUUID(), "Home", worldUuid, "world", 0.5, 64.0, 0.5, 0, 0, 0);
        assertThat(teleportService.checkDestinationSafety(home)).isEqualTo(HomeStatus.SAFE);
    }
}
