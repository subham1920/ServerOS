package net.serveros.performance;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.service.HomeService;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.spawn.listener.SpawnVoidListener;
import net.serveros.modules.spawn.service.SpawnProtectionService;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerMoveEvent;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Performance regression test suite ensuring all Phase 16 optimizations preserve functional correctness.
 */
public class PerformanceRegressionTest {

    @Test
    @DisplayName("[REGRESSION] HomeService getCachedHomes returns unmodifiable snapshot")
    public void testHomeServiceCachedHomesUnmodifiable() {
        ServerOSPlugin mockPlugin = mock(ServerOSPlugin.class);
        StorageService mockStorage = mock(StorageService.class);
        when(mockPlugin.getStorageService()).thenReturn(mockStorage);

        HomeService homeService = new HomeService(mockPlugin);
        UUID uuid = UUID.randomUUID();

        // 1. Uncached player returns empty unmodifiable map
        Map<String, Home> initial = homeService.getCachedHomes(uuid);
        assertNotNull(initial);
        assertTrue(initial.isEmpty());
        assertThrows(UnsupportedOperationException.class, () -> initial.put("test", null));

        // 2. Load homes and verify cached copy
        UUID worldUuid = UUID.randomUUID();
        World mockWorld = mock(World.class);
        when(mockWorld.getName()).thenReturn("world");
        when(mockWorld.getUID()).thenReturn(worldUuid);

        Home home = new Home(uuid, "base", worldUuid, "world", 10.0, 64.0, 20.0, 0f, 0f, System.currentTimeMillis());

        when(mockStorage.loadData(eq("homes"), eq(uuid.toString())))
                .thenReturn(CompletableFuture.completedFuture(java.util.Optional.of(Map.of(
                        "homes", Map.of("base", home.serialize())
                ))));

        Map<String, Home> loaded = homeService.getHomes(uuid).join();
        assertEquals(1, loaded.size());

        Map<String, Home> cached = homeService.getCachedHomes(uuid);
        assertEquals(1, cached.size());
        assertTrue(cached.containsKey("base"));
        assertThrows(UnsupportedOperationException.class, () -> cached.put("new", null));
    }

    @Test
    @DisplayName("[REGRESSION] SpawnVoidListener fast-path skips check when Y unchanged above threshold")
    public void testSpawnVoidListenerFastPath() {
        SpawnProtectionService protectionService = mock(SpawnProtectionService.class);
        when(protectionService.isVoidProtectionEnabled()).thenReturn(true);
        when(protectionService.getVoidThreshold()).thenReturn(-64.0);

        SpawnVoidListener listener = new SpawnVoidListener(protectionService);
        Player player = mock(Player.class);
        World world = mock(World.class);

        // Case 1: Horizontal move above threshold (from Y=64, to Y=64) -> rescue should NOT be attempted
        Location fromAbove = new Location(world, 10, 64, 10);
        Location toAbove = new Location(world, 11, 64, 10);
        PlayerMoveEvent eventHorizontal = new PlayerMoveEvent(player, fromAbove, toAbove);
        listener.onPlayerMove(eventHorizontal);
        verify(protectionService, never()).attemptVoidRescue(any(Player.class));

        // Case 2: Vertical move dropping below threshold (from Y=-60, to Y=-65) -> rescue MUST be attempted
        Location fromDrop = new Location(world, 10, -60, 10);
        Location toVoid = new Location(world, 10, -65, 10);
        PlayerMoveEvent eventVoid = new PlayerMoveEvent(player, fromDrop, toVoid);
        listener.onPlayerMove(eventVoid);
        verify(protectionService, times(1)).attemptVoidRescue(player);
    }
}
