package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.message.MessageService;
import net.serveros.core.permission.PermissionService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnProtectionService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawnVoidProtectionTest {

    private ServerOSPlugin plugin;
    private SpawnService spawnService;
    private SpawnProtectionService protectionService;
    private Player player;
    private World world;
    private ConfigFile config;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        this.world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);
        UUID worldUuid = UUID.randomUUID();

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
        when(player.teleportAsync(Mockito.any())).thenReturn(CompletableFuture.completedFuture(true));

        LocationService locationService = Mockito.mock(LocationService.class);
        when(locationService.checkSafety(Mockito.any())).thenReturn(TeleportSafetyStatus.SAFE);
        when(locationService.isSafeLocation(Mockito.any())).thenReturn(true);
        when(plugin.getLocationService()).thenReturn(locationService);

        MessageService messageService = Mockito.mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        StorageService storageService = Mockito.mock(StorageService.class);
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(plugin.getStorageService()).thenReturn(storageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        this.config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getBoolean("spawn.void-protection.enabled", false)).thenReturn(false);
        when(config.getDouble("spawn.void-protection.y-threshold", -64.0)).thenReturn(-64.0);
        when(config.getBoolean("spawn.void-protection.play-sound", true)).thenReturn(true);
        when(config.getStringList("spawn.void-protection.worlds")).thenReturn(List.of());
        when(plugin.getConfigurationService()).thenReturn(configService);

        PermissionService permissionService = Mockito.mock(PermissionService.class);
        when(permissionService.getPrimaryGroup(player)).thenReturn("default");
        when(plugin.getPermissionService()).thenReturn(permissionService);

        SpawnAuthorizationService authService = Mockito.mock(SpawnAuthorizationService.class);
        this.spawnService = new SpawnService(plugin, authService);
        this.protectionService = new SpawnProtectionService(plugin, spawnService, authService);
    }

    @Test
    @DisplayName("Void rescue should be disabled by default")
    void testVoidRescueDisabledByDefault() {
        assertFalse(protectionService.isVoidProtectionEnabled());
        assertFalse(protectionService.attemptVoidRescue(player));
        verify(player, never()).teleportAsync(Mockito.any());
    }

    @Test
    @DisplayName("Void rescue should trigger when enabled and debounce repeated triggers")
    void testVoidRescueExecutionAndDebounce() {
        when(config.getBoolean("spawn.void-protection.enabled", false)).thenReturn(true);
        Location spawnLoc = new Location(world, 10, 64, 10);
        spawnService.setGlobalSpawn(player, spawnLoc).join();

        assertTrue(protectionService.attemptVoidRescue(player));
        verify(player).setFallDistance(0.0f);
        verify(player).teleportAsync(Mockito.any());

        // Second immediate attempt within 3s debounce should return false
        assertFalse(protectionService.attemptVoidRescue(player));
    }
}
