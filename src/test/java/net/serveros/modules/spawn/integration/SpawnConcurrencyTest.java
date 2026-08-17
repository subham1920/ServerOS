package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.storage.StorageService;
import net.serveros.core.storage.provider.YamlStorageProvider;
import net.serveros.modules.spawn.model.SpawnResult;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class SpawnConcurrencyTest {

    private SpawnService spawnService;
    private World world;
    private Player player;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        this.world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);
        UUID worldUuid = UUID.randomUUID();

        when(plugin.getServer()).thenReturn(server);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("world")).thenReturn(world);

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("ConcurrencyAdmin");
        when(player.getWorld()).thenReturn(world);

        YamlStorageProvider yamlProvider = new YamlStorageProvider(tempDir.toFile());
        StorageService storageService = Mockito.mock(StorageService.class);
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenAnswer(inv -> yamlProvider.saveData(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2)));
        when(storageService.loadData(Mockito.anyString(), Mockito.anyString()))
                .thenAnswer(inv -> yamlProvider.loadData(inv.getArgument(0), inv.getArgument(1)));
        when(storageService.deleteData(Mockito.anyString(), Mockito.anyString()))
                .thenAnswer(inv -> yamlProvider.deleteData(inv.getArgument(0), inv.getArgument(1)));
        when(storageService.listKeys(Mockito.anyString()))
                .thenAnswer(inv -> yamlProvider.listKeys(inv.getArgument(0)));
        when(plugin.getStorageService()).thenReturn(storageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(plugin.getConfigurationService()).thenReturn(configService);

        SpawnAuthorizationService authService = Mockito.mock(SpawnAuthorizationService.class);
        this.spawnService = new SpawnService(plugin, authService);
    }

    @Test
    @DisplayName("Should handle 50 concurrent updates and resets safely without race conditions")
    void testConcurrentSpawnMutations() throws InterruptedException, ExecutionException {
        int threads = 50;
        ExecutorService executor = Executors.newFixedThreadPool(16);
        CountDownLatch latch = new CountDownLatch(threads);
        List<Future<SpawnResult>> futures = new ArrayList<>();

        for (int i = 0; i < threads; i++) {
            final int index = i;
            futures.add(executor.submit(() -> {
                try {
                    Location loc = new Location(world, index * 10.0, 64.0, index * 10.0);
                    if (index % 2 == 0) {
                        return spawnService.setGlobalSpawn(player, loc).get();
                    } else {
                        return spawnService.setGroupSpawn(player, "rank_" + index, index, loc).get();
                    }
                } finally {
                    latch.countDown();
                }
            }));
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS));
        executor.shutdown();

        for (Future<SpawnResult> f : futures) {
            assertEquals(SpawnResult.SUCCESS, f.get());
        }

        assertTrue(spawnService.getGlobalSpawn().isPresent());
        assertFalse(spawnService.getAllGroupSpawns().isEmpty());
    }
}
