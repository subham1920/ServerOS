package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.storage.StorageService;
import net.serveros.core.storage.provider.YamlStorageProvider;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnResult;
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
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class SpawnServicePersistenceTest {

    private ServerOSPlugin plugin;
    private StorageService storageService;
    private SpawnService spawnService;
    private Server server;
    private World world;
    private Player player;
    private UUID worldUuid;

    @BeforeEach
    void setUp(@TempDir Path tempDir) {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.server = Mockito.mock(Server.class);
        this.world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);
        this.worldUuid = UUID.randomUUID();

        when(plugin.getServer()).thenReturn(server);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("world")).thenReturn(world);

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("TestAdmin");
        when(player.getWorld()).thenReturn(world);

        YamlStorageProvider yamlProvider = new YamlStorageProvider(tempDir.toFile());
        this.storageService = Mockito.mock(StorageService.class);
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
    @DisplayName("Should persist and load discrete spawn points independently")
    void shouldPersistAndLoadDiscreteSpawnPoints() throws ExecutionException, InterruptedException {
        Location globalLoc = new Location(world, 0.5, 64.0, 0.5, 90.0f, 0.0f);
        Location firstJoinLoc = new Location(world, 10.0, 70.0, 10.0, 0.0f, 0.0f);
        Location worldLoc = new Location(world, 100.0, 65.0, -100.0, 180.0f, 0.0f);

        // 1. Set global spawn
        SpawnResult res1 = spawnService.setGlobalSpawn(player, globalLoc).get();
        assertEquals(SpawnResult.SUCCESS, res1);

        // 2. Set first-join spawn
        SpawnResult res2 = spawnService.setFirstJoinSpawn(player, firstJoinLoc).get();
        assertEquals(SpawnResult.SUCCESS, res2);

        // 3. Set world spawn
        SpawnResult res3 = spawnService.setWorldSpawn(player, world, worldLoc).get();
        assertEquals(SpawnResult.SUCCESS, res3);

        // 4. Set group spawn
        SpawnResult res4 = spawnService.setGroupSpawn(player, "vip", 100, globalLoc).get();
        assertEquals(SpawnResult.SUCCESS, res4);

        // Verify discrete cache lookup
        Optional<SpawnPoint> optGlobal = spawnService.getGlobalSpawn();
        assertTrue(optGlobal.isPresent());
        assertEquals(0.5, optGlobal.get().x(), 0.001);

        Optional<SpawnPoint> optFirst = spawnService.getFirstJoinSpawn();
        assertTrue(optFirst.isPresent());
        assertEquals(10.0, optFirst.get().x(), 0.001);

        Optional<SpawnPoint> optWorld = spawnService.getWorldSpawn(worldUuid);
        assertTrue(optWorld.isPresent());
        assertEquals(100.0, optWorld.get().x(), 0.001);

        Optional<SpawnPoint> optGroup = spawnService.getGroupSpawn("vip");
        assertTrue(optGroup.isPresent());
        assertEquals("vip", optGroup.get().groupRankId());

        // 5. Delete one spawn point
        SpawnResult delRes = spawnService.resetSpawn("first-join").get();
        assertEquals(SpawnResult.SUCCESS, delRes);
        assertTrue(spawnService.getFirstJoinSpawn().isEmpty());
        assertTrue(spawnService.getGlobalSpawn().isPresent()); // Global is untouched
    }
}
