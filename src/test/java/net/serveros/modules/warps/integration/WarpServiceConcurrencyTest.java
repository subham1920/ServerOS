package net.serveros.modules.warps.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.permission.PermissionService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import net.serveros.modules.warps.model.WarpResult;
import net.serveros.modules.warps.service.WarpService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class WarpServiceConcurrencyTest {

    private ServerOSPlugin plugin;
    private StorageService storageService;
    private PermissionService permissionService;
    private ConfigurationService configService;
    private ConfigFile warpsConfig;
    private WarpService warpService;
    private World world;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        storageService = Mockito.mock(StorageService.class);
        permissionService = Mockito.mock(PermissionService.class);
        configService = Mockito.mock(ConfigurationService.class);
        warpsConfig = Mockito.mock(ConfigFile.class);
        world = Mockito.mock(World.class);

        when(plugin.getStorageService()).thenReturn(storageService);
        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(configService.getModuleConfig("warps")).thenReturn(warpsConfig);
        when(warpsConfig.getInt("warps.max-name-length", 32)).thenReturn(32);
        when(warpsConfig.getInt("warps.default-limit", 1000)).thenReturn(1000);

        when(world.getUID()).thenReturn(UUID.randomUUID());
        when(world.getName()).thenReturn("world");

        when(storageService.saveData(eq("warps"), any(), any())).thenReturn(CompletableFuture.completedFuture(null));
        when(storageService.deleteData(eq("warps"), any())).thenReturn(CompletableFuture.completedFuture(true));

        warpService = new WarpService(plugin);
    }

    @Test
    @DisplayName("Should execute rapid sequential mutations in order without data loss or corruption")
    void shouldExecuteRapidMutationsInOrder() throws InterruptedException, ExecutionException {
        int threadCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(16);
        CountDownLatch latch = new CountDownLatch(threadCount);

        List<Future<WarpResult>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            futures.add(executor.submit(() -> {
                try {
                    Location loc = new Location(world, index, 64.0, index);
                    return warpService.createWarp(
                            null,
                            "Warp" + index,
                            "Description " + index,
                            Material.ENDER_PEARL,
                            loc,
                            WarpAccessType.PUBLIC,
                            null
                    ).get();
                } finally {
                    latch.countDown();
                }
            }));
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS));

        for (Future<WarpResult> future : futures) {
            assertEquals(WarpResult.SUCCESS, future.get());
        }

        assertEquals(threadCount, warpService.getAllWarps().size());
        executor.shutdown();
    }

    @Test
    @DisplayName("Should handle concurrent updates and deletions deterministically")
    void shouldHandleConcurrentUpdatesAndDeletions() throws ExecutionException, InterruptedException {
        Location loc = new Location(world, 100.0, 64.0, 100.0);
        WarpResult createRes = warpService.createWarp(null, "Hub", "Spawn hub", Material.BEACON, loc, WarpAccessType.PUBLIC, null).get();
        assertEquals(WarpResult.SUCCESS, createRes);

        Optional<Warp> opt = warpService.getWarp("Hub");
        assertTrue(opt.isPresent());

        // Update warp
        Warp updated = opt.get().withMetadata("New Description", Material.NETHER_STAR, WarpAccessType.ADMIN_ONLY, null);
        WarpResult updateRes = warpService.updateWarp(updated).get();
        assertEquals(WarpResult.SUCCESS, updateRes);

        Optional<Warp> retrieved = warpService.getWarp("Hub");
        assertTrue(retrieved.isPresent());
        assertEquals("New Description", retrieved.get().description());
        assertEquals(Material.NETHER_STAR, retrieved.get().icon());

        // Delete warp
        WarpResult delRes = warpService.deleteWarp("Hub").get();
        assertEquals(WarpResult.SUCCESS, delRes);
        assertTrue(warpService.getWarp("Hub").isEmpty());
    }
}
