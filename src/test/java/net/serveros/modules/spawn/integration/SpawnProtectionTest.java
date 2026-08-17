package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.spawn.listener.SpawnProtectionListener;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnProtectionService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawnProtectionTest {

    private ServerOSPlugin plugin;
    private SpawnService spawnService;
    private SpawnProtectionService protectionService;
    private SpawnAuthorizationService authService;
    private SpawnProtectionListener listener;
    private Player player;
    private World world;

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
        when(player.getName()).thenReturn("Builder");
        when(player.getWorld()).thenReturn(world);

        StorageService storageService = Mockito.mock(StorageService.class);
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(plugin.getStorageService()).thenReturn(storageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getBoolean("spawn.protection.enabled", false)).thenReturn(true);
        when(config.getInt("spawn.protection.radius", 16)).thenReturn(16);
        when(config.getBoolean("spawn.protection.prevent-block-break", true)).thenReturn(true);
        when(config.getBoolean("spawn.protection.prevent-block-place", true)).thenReturn(true);
        when(plugin.getConfigurationService()).thenReturn(configService);

        net.serveros.core.message.MessageService messageService = Mockito.mock(net.serveros.core.message.MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        this.authService = Mockito.mock(SpawnAuthorizationService.class);
        this.spawnService = new SpawnService(plugin, authService);
        this.protectionService = new SpawnProtectionService(plugin, spawnService, authService);
        this.listener = new SpawnProtectionListener(plugin, protectionService, authService);
    }

    @Test
    @DisplayName("Should detect protected location within radius")
    void testRadiusDetection() {
        Location spawnLoc = new Location(world, 100, 64, 100);
        spawnService.setGlobalSpawn(player, spawnLoc).join();

        Location nearLoc = new Location(world, 105, 64, 105);
        Location farLoc = new Location(world, 200, 64, 200);

        assertTrue(protectionService.isProtectedLocation(nearLoc));
        assertFalse(protectionService.isProtectedLocation(farLoc));
    }

    @Test
    @DisplayName("Should cancel block break in protected area for non-bypass player")
    void testBlockBreakCancelled() {
        Location spawnLoc = new Location(world, 100, 64, 100);
        spawnService.setGlobalSpawn(player, spawnLoc).join();

        Block block = Mockito.mock(Block.class);
        when(block.getLocation()).thenReturn(new Location(world, 105, 64, 105));

        when(authService.canBypassProtection(player)).thenReturn(false);

        BlockBreakEvent event = new BlockBreakEvent(block, player);
        listener.onBlockBreak(event);

        assertTrue(event.isCancelled());
    }

    @Test
    @DisplayName("Should allow block break when player has bypass permission")
    void testBlockBreakAllowedWithBypass() {
        Location spawnLoc = new Location(world, 100, 64, 100);
        spawnService.setGlobalSpawn(player, spawnLoc).join();

        Block block = Mockito.mock(Block.class);
        when(block.getLocation()).thenReturn(new Location(world, 105, 64, 105));

        when(authService.canBypassProtection(player)).thenReturn(true);

        BlockBreakEvent event = new BlockBreakEvent(block, player);
        listener.onBlockBreak(event);

        assertFalse(event.isCancelled());
    }
}
