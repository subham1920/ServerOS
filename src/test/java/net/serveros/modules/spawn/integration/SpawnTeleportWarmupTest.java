package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.cooldown.CooldownService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.message.MessageService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnTeleportService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawnTeleportWarmupTest {

    private ServerOSPlugin plugin;
    private Server server;
    private BukkitScheduler scheduler;
    private SpawnAuthorizationService authService;
    private SpawnTeleportService teleportService;
    private LocationService locationService;
    private MessageService messageService;
    private Player player;
    private World world;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.server = Mockito.mock(Server.class);
        this.scheduler = Mockito.mock(BukkitScheduler.class);
        this.world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("TestPlayer");
        when(player.isOnline()).thenReturn(true);
        when(player.getLocation()).thenReturn(new Location(world, 0, 64, 0));
        when(player.teleportAsync(Mockito.any())).thenReturn(CompletableFuture.completedFuture(true));

        this.locationService = Mockito.mock(LocationService.class);
        when(locationService.checkSafety(Mockito.any())).thenReturn(TeleportSafetyStatus.SAFE);
        when(plugin.getLocationService()).thenReturn(locationService);

        this.messageService = Mockito.mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getInt("spawn.teleport.delay-seconds", 5)).thenReturn(5);
        when(config.getBoolean("spawn.teleport.cancel-on-movement", true)).thenReturn(true);
        when(config.getDouble("spawn.teleport.movement-threshold", 0.1)).thenReturn(0.1);
        when(config.getBoolean("spawn.teleport.cancel-on-damage", true)).thenReturn(true);
        when(plugin.getConfigurationService()).thenReturn(configService);

        PermissionService permissionService = Mockito.mock(PermissionService.class);
        when(plugin.getPermissionService()).thenReturn(permissionService);

        CooldownService cooldownService = Mockito.mock(CooldownService.class);
        when(plugin.getCooldownService()).thenReturn(cooldownService);

        this.authService = Mockito.mock(SpawnAuthorizationService.class);
        this.teleportService = new SpawnTeleportService(plugin, authService);

        BukkitTask dummyTask = Mockito.mock(BukkitTask.class);
        when(scheduler.runTaskTimer(eq(plugin), Mockito.any(Runnable.class), eq(20L), eq(20L))).thenReturn(dummyTask);
    }

    @Test
    @DisplayName("Should schedule warmup when player has no bypass permission")
    void testWarmupScheduled() {
        when(authService.canBypassWarmup(player)).thenReturn(false);
        Location destination = new Location(world, 100, 64, 100);

        teleportService.startTeleport(player, destination, SpawnType.GLOBAL, "Global Spawn");

        assertTrue(teleportService.hasActiveWarmup(player.getUniqueId()));
        verify(scheduler).runTaskTimer(eq(plugin), Mockito.any(Runnable.class), eq(20L), eq(20L));
    }

    @Test
    @DisplayName("Should bypass warmup when player holds bypass permission")
    void testWarmupBypassed() {
        when(authService.canBypassWarmup(player)).thenReturn(true);
        Location destination = new Location(world, 100, 64, 100);

        teleportService.startTeleport(player, destination, SpawnType.GLOBAL, "Global Spawn");

        assertFalse(teleportService.hasActiveWarmup(player.getUniqueId()));
        verify(player).teleportAsync(destination);
    }

    @Test
    @DisplayName("Should cancel warmup cleanly")
    void testWarmupCancellation() {
        when(authService.canBypassWarmup(player)).thenReturn(false);
        Location destination = new Location(world, 100, 64, 100);

        teleportService.startTeleport(player, destination, SpawnType.GLOBAL, "Global Spawn");
        assertTrue(teleportService.hasActiveWarmup(player.getUniqueId()));

        teleportService.cancelWarmup(player.getUniqueId(), false);
        assertFalse(teleportService.hasActiveWarmup(player.getUniqueId()));
    }
}
