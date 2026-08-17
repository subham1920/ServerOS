package net.serveros.modules.spawn.integration;

import com.destroystokyo.paper.event.player.PlayerPostRespawnEvent;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.spawn.listener.SpawnRespawnListener;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawnRespawnTest {

    private ServerOSPlugin plugin;
    private SpawnService spawnService;
    private SpawnRespawnListener listener;
    private World world;
    private UUID worldUuid;
    private Player player;
    private ConfigFile config;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        this.world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);
        this.worldUuid = UUID.randomUUID();

        when(plugin.getServer()).thenReturn(server);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");
        when(world.getSpawnLocation()).thenReturn(new Location(world, 0, 64, 0));
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("world")).thenReturn(world);

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("TestPlayer");
        when(player.getWorld()).thenReturn(world);
        when(player.isOnline()).thenReturn(true);

        LocationService locationService = Mockito.mock(LocationService.class);
        when(locationService.checkSafety(Mockito.any())).thenReturn(TeleportSafetyStatus.SAFE);
        when(locationService.isSafeLocation(Mockito.any())).thenReturn(true);
        when(plugin.getLocationService()).thenReturn(locationService);

        StorageService storageService = Mockito.mock(StorageService.class);
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(plugin.getStorageService()).thenReturn(storageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        this.config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getString("spawn.world-selection.mode", "GLOBAL_FIRST")).thenReturn("GLOBAL_FIRST");
        when(config.getBoolean("spawn.world-selection.fallback-to-vanilla", true)).thenReturn(true);
        when(config.getBoolean("spawn.respawn.force-server-spawn", false)).thenReturn(false);
        when(config.getBoolean("spawn.respawn.override-bed-spawn", false)).thenReturn(false);
        when(config.getBoolean("spawn.respawn.override-anchor-spawn", false)).thenReturn(false);
        when(plugin.getConfigurationService()).thenReturn(configService);

        net.serveros.core.permission.PermissionService permissionService = Mockito.mock(net.serveros.core.permission.PermissionService.class);
        when(permissionService.getPrimaryGroup(player)).thenReturn("default");
        when(plugin.getPermissionService()).thenReturn(permissionService);

        SpawnAuthorizationService authService = Mockito.mock(SpawnAuthorizationService.class);
        this.spawnService = new SpawnService(plugin, authService);
        this.listener = new SpawnRespawnListener(plugin, spawnService);
    }

    @Test
    @DisplayName("Should preserve vanilla bed spawn when override-bed-spawn is false")
    void testPreservesBedSpawn() {
        Location globalLoc = new Location(world, 10.0, 64.0, 10.0);
        spawnService.setGlobalSpawn(player, globalLoc).join();

        Location bedLoc = new Location(world, 500.0, 70.0, 500.0);
        PlayerRespawnEvent event = new PlayerRespawnEvent(player, bedLoc, true);

        listener.onPlayerRespawn(event);

        assertEquals(500.0, event.getRespawnLocation().getX(), 0.001);
    }

    @Test
    @DisplayName("Should route to ServerOS spawn when player has no bed/anchor")
    void testRoutesToSpawnWhenNoBed() {
        Location globalLoc = new Location(world, 10.0, 64.0, 10.0);
        spawnService.setGlobalSpawn(player, globalLoc).join();

        Location defaultLoc = new Location(world, 0.0, 64.0, 0.0);
        PlayerRespawnEvent event = new PlayerRespawnEvent(player, defaultLoc, false);

        listener.onPlayerRespawn(event);

        assertEquals(10.0, event.getRespawnLocation().getX(), 0.001);
    }

    @Test
    @DisplayName("Should override bed spawn when override-bed-spawn is enabled")
    void testOverridesBedWhenConfigured() {
        when(config.getBoolean("spawn.respawn.override-bed-spawn", false)).thenReturn(true);

        Location globalLoc = new Location(world, 10.0, 64.0, 10.0);
        spawnService.setGlobalSpawn(player, globalLoc).join();

        Location bedLoc = new Location(world, 500.0, 70.0, 500.0);
        PlayerRespawnEvent event = new PlayerRespawnEvent(player, bedLoc, true);

        listener.onPlayerRespawn(event);

        assertEquals(10.0, event.getRespawnLocation().getX(), 0.001);
    }
}
