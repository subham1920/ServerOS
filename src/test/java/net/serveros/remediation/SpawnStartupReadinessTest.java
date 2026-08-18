package net.serveros.remediation;

import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.spawn.listener.SpawnSpawnLocationListener;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Regression Test Suite for BUG-P16-003: SpawnModule Startup Readiness & First-Join Routing.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class SpawnStartupReadinessTest {

    private ServerOSPlugin plugin;
    private Server server;
    private StorageService storageService;
    private ConfigurationService configurationService;
    private LocationService locationService;
    private SpawnAuthorizationService authService;
    private World world;
    private UUID worldUuid;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        storageService = mock(StorageService.class);
        configurationService = mock(ConfigurationService.class);
        locationService = mock(LocationService.class);
        authService = mock(SpawnAuthorizationService.class);

        worldUuid = UUID.randomUUID();
        world = mock(World.class);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getStorageService()).thenReturn(storageService);
        when(plugin.getConfigurationService()).thenReturn(configurationService);
        when(plugin.getLocationService()).thenReturn(locationService);
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("world")).thenReturn(world);
        when(locationService.isSafeLocation(any())).thenReturn(true);

        ConfigFile config = mock(ConfigFile.class);
        when(configurationService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getBoolean(eq("spawn.first-join.enabled"), anyBoolean())).thenReturn(true);
        when(config.getBoolean(eq("spawn.join.force-spawn-on-join"), anyBoolean())).thenReturn(true);
        when(config.getString(eq("spawn.world-selection.mode"), anyString())).thenReturn("GLOBAL_FIRST");
        when(config.getBoolean(eq("spawn.world-selection.fallback-to-vanilla"), anyBoolean())).thenReturn(true);
    }

    @Test
    @DisplayName("[INTEGRATION] Async player connection during slow startup awaits initialization and routes to first-join spawn")
    void testImmediateConnectionAwaitsStartupReadiness() {
        Location firstJoinLoc = new Location(world, 100.0, 64.0, 100.0);
        SpawnPoint firstJoinPoint = SpawnPoint.fromLocation(SpawnService.KEY_FIRST_JOIN, SpawnType.FIRST_JOIN, firstJoinLoc, UUID.randomUUID(), "Admin", 0, "");

        when(storageService.listKeys("spawns")).thenReturn(CompletableFuture.completedFuture(List.of(SpawnService.KEY_FIRST_JOIN)));
        when(storageService.loadData("spawns", SpawnService.KEY_FIRST_JOIN)).thenReturn(
                CompletableFuture.supplyAsync(() -> {
                    try {
                        Thread.sleep(40); // Simulate delayed storage read
                    } catch (InterruptedException ignored) {}
                    return Optional.of(firstJoinPoint.serialize());
                })
        );

        SpawnService spawnService = new SpawnService(plugin, authService);
        // Start async initialization
        spawnService.init();

        SpawnSpawnLocationListener listener = new SpawnSpawnLocationListener(plugin, spawnService);

        Location vanillaLoc = new Location(world, 0.0, 64.0, 0.0);
        AsyncPlayerSpawnLocationEvent event = mock(AsyncPlayerSpawnLocationEvent.class);
        when(event.isNewPlayer()).thenReturn(true);
        when(event.getSpawnLocation()).thenReturn(vanillaLoc);

        // Dispatched while storage is still reading in background
        listener.onAsyncPlayerSpawnLocation(event);

        // Verification: Even with 40ms storage delay, listener awaited readiness and set first-join spawn!
        verify(event).setSpawnLocation(argThat(loc -> loc.getX() == 100.0 && loc.getZ() == 100.0));
    }

    @Test
    @DisplayName("[INTEGRATION] Returning player receives configured global spawn on join")
    void testReturningPlayerGlobalSpawn() {
        Location globalLoc = new Location(world, 50.0, 70.0, 50.0);
        SpawnPoint globalPoint = SpawnPoint.fromLocation(SpawnService.KEY_GLOBAL, SpawnType.GLOBAL, globalLoc, UUID.randomUUID(), "Admin", 0, "");

        when(storageService.listKeys("spawns")).thenReturn(CompletableFuture.completedFuture(List.of(SpawnService.KEY_GLOBAL)));
        when(storageService.loadData("spawns", SpawnService.KEY_GLOBAL)).thenReturn(CompletableFuture.completedFuture(Optional.of(globalPoint.serialize())));

        SpawnService spawnService = new SpawnService(plugin, authService);
        spawnService.init().join();

        SpawnSpawnLocationListener listener = new SpawnSpawnLocationListener(plugin, spawnService);

        Location defaultLoc = new Location(world, 0.0, 64.0, 0.0);
        AsyncPlayerSpawnLocationEvent event = mock(AsyncPlayerSpawnLocationEvent.class);
        when(event.isNewPlayer()).thenReturn(false);
        when(event.getSpawnLocation()).thenReturn(defaultLoc);

        listener.onAsyncPlayerSpawnLocation(event);

        verify(event).setSpawnLocation(argThat(loc -> loc.getX() == 50.0 && loc.getY() == 70.0));
    }

    @Test
    @DisplayName("[INTEGRATION] Vanilla fallback occurs when no custom spawns are configured")
    void testVanillaFallbackWhenNoSpawns() {
        when(storageService.listKeys("spawns")).thenReturn(CompletableFuture.completedFuture(Collections.emptyList()));

        SpawnService spawnService = new SpawnService(plugin, authService);
        spawnService.init().join();

        SpawnSpawnLocationListener listener = new SpawnSpawnLocationListener(plugin, spawnService);

        Location vanillaLoc = new Location(world, 0.0, 64.0, 0.0);
        AsyncPlayerSpawnLocationEvent event = mock(AsyncPlayerSpawnLocationEvent.class);
        when(event.isNewPlayer()).thenReturn(false);
        when(event.getSpawnLocation()).thenReturn(vanillaLoc);

        listener.onAsyncPlayerSpawnLocation(event);

        // Vanilla location remains unchanged
        verify(event, never()).setSpawnLocation(any());
    }
}
