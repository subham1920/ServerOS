package net.serveros.remediation;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.message.MessageService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.homes.listener.HomeTeleportListener;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.service.HomeService;
import net.serveros.modules.homes.service.HomeTeleportService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

/**
 * Regression Test Suite for BUG-P16-006: Home Teleport Damage Cancellation Messaging.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class HomeTeleportDamageCancellationTest {

    private ServerOSPlugin plugin;
    private Server server;
    private MessageService messageService;
    private ConfigurationService configService;
    private PermissionService permissionService;
    private LocationService locationService;
    private HomeService homeService;
    private BukkitScheduler scheduler;
    private Player player;
    private UUID playerUuid;
    private World world;
    private UUID worldUuid;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        messageService = mock(MessageService.class);
        configService = mock(ConfigurationService.class);
        permissionService = mock(PermissionService.class);
        locationService = mock(LocationService.class);
        homeService = mock(HomeService.class);
        scheduler = mock(BukkitScheduler.class);

        worldUuid = UUID.randomUUID();
        world = mock(World.class);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");

        when(plugin.getServer()).thenReturn(server);
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("world")).thenReturn(world);

        when(plugin.getMessageService()).thenReturn(messageService);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(plugin.getLocationService()).thenReturn(locationService);
        when(server.getScheduler()).thenReturn(scheduler);

        ConfigFile config = mock(ConfigFile.class);
        when(configService.getModuleConfig("homes")).thenReturn(config);
        when(config.getInt(eq("homes.teleport-delay-seconds"), anyInt())).thenReturn(3);
        when(config.getBoolean(eq("homes.cancel-on-movement"), anyBoolean())).thenReturn(true);
        when(config.getDouble(eq("homes.movement-threshold"), anyDouble())).thenReturn(0.5);

        when(locationService.checkSafety(any())).thenReturn(TeleportSafetyStatus.SAFE);
        when(locationService.isSafeLocation(any())).thenReturn(true);

        playerUuid = UUID.randomUUID();
        player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.isOnline()).thenReturn(true);
        when(player.getName()).thenReturn("Steve");
        when(server.getPlayer(playerUuid)).thenReturn(player);
        when(permissionService.hasPermission(player, "serveros.homes.teleport.bypass-warmup")).thenReturn(false);

        BukkitTask task = mock(BukkitTask.class);
        when(scheduler.runTaskTimer(eq(plugin), any(Runnable.class), anyLong(), anyLong())).thenReturn(task);
    }

    @Test
    @DisplayName("[INTEGRATION] EntityDamageEvent sends damage-specific cancellation message key")
    void testDamageCancellationSendsDamageMessage() {
        HomeTeleportService teleportService = new HomeTeleportService(plugin);
        HomeTeleportListener listener = new HomeTeleportListener(teleportService, homeService);

        Home home = new Home(playerUuid, "base", worldUuid, "world", 10.0, 64.0, 10.0, 0f, 0f, 1000L);
        Location startLoc = new Location(world, 0.0, 64.0, 0.0);
        when(player.getLocation()).thenReturn(startLoc);

        // Initiate warmup
        teleportService.startTeleport(player, home);
        assertTrue(teleportService.hasActiveTeleport(playerUuid));

        // Damage player while standing still
        EntityDamageEvent damageEvent = mock(EntityDamageEvent.class);
        when(damageEvent.getEntity()).thenReturn(player);

        listener.onEntityDamage(damageEvent);

        assertFalse(teleportService.hasActiveTeleport(playerUuid));
        // Verify damage-specific message was dispatched
        verify(messageService).send(eq(player), eq("homes.teleport.cancelled-damage"), any());
        verify(messageService, never()).send(eq(player), eq("homes.teleport.cancelled-movement"), any());
    }

    @Test
    @DisplayName("[INTEGRATION] PlayerMoveEvent exceeding threshold sends movement-specific cancellation message key")
    void testMovementCancellationSendsMovementMessage() {
        HomeTeleportService teleportService = new HomeTeleportService(plugin);
        HomeTeleportListener listener = new HomeTeleportListener(teleportService, homeService);

        Home home = new Home(playerUuid, "base", worldUuid, "world", 10.0, 64.0, 10.0, 0f, 0f, 1000L);
        Location startLoc = new Location(world, 0.0, 64.0, 0.0);
        when(player.getLocation()).thenReturn(startLoc);

        teleportService.startTeleport(player, home);
        assertTrue(teleportService.hasActiveTeleport(playerUuid));

        // Move 2 blocks away
        Location movedLoc = new Location(world, 2.0, 64.0, 0.0);
        PlayerMoveEvent moveEvent = mock(PlayerMoveEvent.class);
        when(moveEvent.getPlayer()).thenReturn(player);
        when(moveEvent.getFrom()).thenReturn(startLoc);
        when(moveEvent.getTo()).thenReturn(movedLoc);

        listener.onPlayerMove(moveEvent);

        assertFalse(teleportService.hasActiveTeleport(playerUuid));
        // Verify movement-specific message was dispatched
        verify(messageService).send(eq(player), eq("homes.teleport.cancelled-movement"), any());
        verify(messageService, never()).send(eq(player), eq("homes.teleport.cancelled-damage"), any());
    }
}
