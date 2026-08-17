package net.serveros.modules.homes.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.permission.PermissionService;
import net.serveros.core.storage.StorageService;
import net.serveros.core.storage.provider.YamlStorageProvider;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeResult;
import net.serveros.modules.homes.service.HomeService;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class HomeServiceConcurrencyTest {

    @TempDir
    Path tempDir;

    private HomeService homeService;
    private YamlStorageProvider storageProvider;

    @BeforeEach
    void setUp() {
        storageProvider = new YamlStorageProvider(tempDir.toFile());
        storageProvider.init().join();

        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        StorageService storageService = Mockito.mock(StorageService.class);
        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        PermissionService permissionService = Mockito.mock(PermissionService.class);
        ConfigFile homesConfig = Mockito.mock(ConfigFile.class);

        when(plugin.getStorageService()).thenReturn(storageService);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(configService.getModuleConfig("homes")).thenReturn(homesConfig);
        when(homesConfig.getInt("homes.default-limit", 5)).thenReturn(20);
        when(homesConfig.getInt("homes.max-name-length", 32)).thenReturn(32);

        // Forward storageService calls to real YamlStorageProvider
        when(storageService.loadData(Mockito.anyString(), Mockito.anyString()))
                .thenAnswer(inv -> storageProvider.loadData(inv.getArgument(0), inv.getArgument(1)));
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenAnswer(inv -> storageProvider.saveData(inv.getArgument(0), inv.getArgument(1), inv.getArgument(2)));
        when(storageService.deleteData(Mockito.anyString(), Mockito.anyString()))
                .thenAnswer(inv -> storageProvider.deleteData(inv.getArgument(0), inv.getArgument(1)));

        homeService = new HomeService(plugin);
    }

    @AfterEach
    void tearDown() {
        homeService.shutdown();
        storageProvider.close().join();
    }

    @Test
    @DisplayName("Should execute rapid sequential mutations in order without data loss")
    void testSequentialMutations() {
        UUID playerUuid = UUID.randomUUID();
        UUID worldUuid = UUID.randomUUID();

        World world = Mockito.mock(World.class);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");

        Player player = Mockito.mock(Player.class);
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.isOp()).thenReturn(false);

        // Perform 5 concurrent setHome operations
        List<CompletableFuture<HomeResult>> futures = new ArrayList<>();
        for (int i = 1; i <= 5; i++) {
            Location loc = new Location(world, i * 10.0, 64.0, i * 10.0);
            futures.add(homeService.setHome(player, "Home_" + i, loc));
        }

        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        for (CompletableFuture<HomeResult> f : futures) {
            assertThat(f.join()).isEqualTo(HomeResult.SUCCESS);
        }

        Map<String, Home> savedHomes = homeService.getHomes(playerUuid).join();
        assertThat(savedHomes).hasSize(5);
        assertThat(savedHomes).containsKey("home_1");
        assertThat(savedHomes).containsKey("home_5");

        // Delete Home_3
        HomeResult delResult = homeService.deleteHome(playerUuid, "Home_3").join();
        assertThat(delResult).isEqualTo(HomeResult.SUCCESS);

        Map<String, Home> afterDelete = homeService.getHomes(playerUuid).join();
        assertThat(afterDelete).hasSize(4);
        assertThat(afterDelete).doesNotContainKey("home_3");

        // Reload from disk into fresh service instance to verify persistence integrity
        homeService.invalidateCache(playerUuid);
        Map<String, Home> reloaded = homeService.getHomes(playerUuid).join();
        assertThat(reloaded).hasSize(4);
        assertThat(reloaded).doesNotContainKey("home_3");
        assertThat(reloaded.get("home_1").x()).isEqualTo(10.0);
    }
}
