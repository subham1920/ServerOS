package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.module.ModuleManager;
import net.serveros.core.permission.PermissionService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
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

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class SpawnRoutingResolutionTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private Player player;
    private UUID worldUuid;
    private SpawnService spawnService;
    private LocationService locationService;
    private RankService rankService;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.server = Mockito.mock(Server.class);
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

        this.locationService = Mockito.mock(LocationService.class);
        when(locationService.checkSafety(Mockito.any())).thenReturn(TeleportSafetyStatus.SAFE);
        when(locationService.isSafeLocation(Mockito.any())).thenReturn(true);
        when(plugin.getLocationService()).thenReturn(locationService);

        StorageService storageService = Mockito.mock(StorageService.class);
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(plugin.getStorageService()).thenReturn(storageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getString("spawn.world-selection.mode", "GLOBAL_FIRST")).thenReturn("GLOBAL_FIRST");
        when(config.getBoolean("spawn.world-selection.fallback-to-vanilla", true)).thenReturn(true);
        when(plugin.getConfigurationService()).thenReturn(configService);

        PermissionService permissionService = Mockito.mock(PermissionService.class);
        when(permissionService.getPrimaryGroup(player)).thenReturn("default");
        when(plugin.getPermissionService()).thenReturn(permissionService);

        ModuleManager moduleManager = Mockito.mock(ModuleManager.class);
        RanksModule ranksModule = Mockito.mock(RanksModule.class);
        this.rankService = Mockito.mock(RankService.class);
        when(ranksModule.getRankService()).thenReturn(rankService);
        when(moduleManager.getModule("ranks")).thenReturn(Optional.of(ranksModule));
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        SpawnAuthorizationService authService = Mockito.mock(SpawnAuthorizationService.class);
        this.spawnService = new SpawnService(plugin, authService);
    }

    @Test
    @DisplayName("GLOBAL_FIRST mode should prioritize global spawn over world spawn")
    void testGlobalFirstPriority() {
        Location globalLoc = new Location(world, 10.0, 64.0, 10.0);
        Location worldLoc = new Location(world, 50.0, 70.0, 50.0);

        spawnService.setGlobalSpawn(player, globalLoc).join();
        spawnService.setWorldSpawn(player, world, worldLoc).join();

        var resolved = spawnService.resolveSpawn(player, SpawnRoutingMode.GLOBAL_FIRST, false);
        assertEquals(SpawnType.GLOBAL, resolved.type());
        assertEquals(10.0, resolved.location().getX(), 0.001);
    }

    @Test
    @DisplayName("WORLD_FIRST mode should prioritize current world spawn over global spawn")
    void testWorldFirstPriority() {
        Location globalLoc = new Location(world, 10.0, 64.0, 10.0);
        Location worldLoc = new Location(world, 50.0, 70.0, 50.0);

        spawnService.setGlobalSpawn(player, globalLoc).join();
        spawnService.setWorldSpawn(player, world, worldLoc).join();

        var resolved = spawnService.resolveSpawn(player, SpawnRoutingMode.WORLD_FIRST, false);
        assertEquals(SpawnType.WORLD, resolved.type());
        assertEquals(50.0, resolved.location().getX(), 0.001);
    }

    @Test
    @DisplayName("Group spawn should take precedence over global and world spawn for qualifying player")
    void testGroupSpawnPrecedence() {
        Location globalLoc = new Location(world, 10.0, 64.0, 10.0);
        Location vipLoc = new Location(world, 200.0, 80.0, 200.0);

        spawnService.setGlobalSpawn(player, globalLoc).join();
        spawnService.setGroupSpawn(player, "vip", 100, vipLoc).join();

        EffectiveRank vipRank = new EffectiveRank("Internal", "vip", "VIP", 100, "[VIP]", "", java.util.Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(player.getUniqueId())).thenReturn(CompletableFuture.completedFuture(vipRank));

        var resolved = spawnService.resolveSpawn(player, SpawnRoutingMode.GLOBAL_FIRST, false);
        assertEquals(SpawnType.GROUP, resolved.type());
        assertEquals(200.0, resolved.location().getX(), 0.001);
    }

    @Test
    @DisplayName("Should fallback to vanilla world spawn when no ServerOS spawns exist")
    void testVanillaFallback() {
        var resolved = spawnService.resolveSpawn(player, SpawnRoutingMode.GLOBAL_FIRST, false);
        assertEquals(SpawnType.WORLD, resolved.type());
        assertEquals(0.0, resolved.location().getX(), 0.001);
    }
}
