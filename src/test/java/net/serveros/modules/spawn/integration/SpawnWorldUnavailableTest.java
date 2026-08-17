package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.permission.PermissionService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnRoutingMode;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class SpawnWorldUnavailableTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private UUID worldUuid;
    private Player player;
    private SpawnService spawnService;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.server = Mockito.mock(Server.class);
        this.world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);
        this.worldUuid = UUID.randomUUID();

        when(plugin.getServer()).thenReturn(server);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("custom_world");
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("custom_world")).thenReturn(world);

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("Explorer");
        when(player.getWorld()).thenReturn(world);

        LocationService locationService = new LocationService(plugin);
        when(plugin.getLocationService()).thenReturn(locationService);

        StorageService storageService = Mockito.mock(StorageService.class);
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(plugin.getStorageService()).thenReturn(storageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getString("spawn.world-selection.mode", "GLOBAL_FIRST")).thenReturn("GLOBAL_FIRST");
        when(config.getBoolean("spawn.world-selection.fallback-to-vanilla", false)).thenReturn(false);
        when(plugin.getConfigurationService()).thenReturn(configService);

        PermissionService permissionService = Mockito.mock(PermissionService.class);
        when(permissionService.getPrimaryGroup(player)).thenReturn("default");
        when(plugin.getPermissionService()).thenReturn(permissionService);

        SpawnAuthorizationService authService = Mockito.mock(SpawnAuthorizationService.class);
        this.spawnService = new SpawnService(plugin, authService);
    }

    @Test
    @DisplayName("Should preserve spawn record when world is unloaded and recover when world re-appears")
    void testWorldUnloadAndRecovery() {
        Location customLoc = new Location(world, 150.0, 70.0, -150.0);
        spawnService.setGlobalSpawn(player, customLoc).join();

        // 1. World is active
        SpawnPoint point = spawnService.getGlobalSpawn().orElseThrow();
        assertNotNull(point.toLocation(server));

        // 2. World gets unloaded / deleted
        when(server.getWorld(worldUuid)).thenReturn(null);
        when(server.getWorld("custom_world")).thenReturn(null);

        assertNull(point.toLocation(server));
        var resolvedUnavailable = spawnService.resolveSpawn(player, SpawnRoutingMode.GLOBAL_FIRST, false);
        assertEquals(TeleportSafetyStatus.WORLD_UNAVAILABLE, resolvedUnavailable.safetyStatus());
        assertFalse(resolvedUnavailable.isTeleportable());

        // Spawn record is still preserved in cache
        assertTrue(spawnService.getGlobalSpawn().isPresent());

        // 3. World gets reloaded with same UUID
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("custom_world")).thenReturn(world);

        Location recovered = point.toLocation(server);
        assertNotNull(recovered);
        assertEquals(150.0, recovered.getX(), 0.001);
    }
}
