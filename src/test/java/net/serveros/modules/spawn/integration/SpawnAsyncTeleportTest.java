package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.cooldown.CooldownService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.message.MessageService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnTeleportService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawnAsyncTeleportTest {

    private ServerOSPlugin plugin;
    private SpawnTeleportService teleportService;
    private Player player;
    private World world;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        BukkitScheduler scheduler = Mockito.mock(BukkitScheduler.class);
        this.world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);

        // Immediate execution for sync scheduler tasks
        when(scheduler.runTask(eq(plugin), Mockito.any(Runnable.class))).thenAnswer(inv -> {
            Runnable r = inv.getArgument(1);
            r.run();
            return null;
        });

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("TestPlayer");
        when(player.isOnline()).thenReturn(true);
        when(player.getLocation()).thenReturn(new Location(world, 0.0, 64.0, 0.0));
        when(player.teleportAsync(Mockito.any())).thenReturn(CompletableFuture.completedFuture(true));

        LocationService locationService = Mockito.mock(LocationService.class);
        when(locationService.checkSafety(Mockito.any())).thenReturn(TeleportSafetyStatus.SAFE);
        when(plugin.getLocationService()).thenReturn(locationService);

        MessageService messageService = Mockito.mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getDouble("spawn.teleport.cooldown-seconds", 0.0)).thenReturn(0.0);
        when(plugin.getConfigurationService()).thenReturn(configService);

        PermissionService permissionService = Mockito.mock(PermissionService.class);
        when(plugin.getPermissionService()).thenReturn(permissionService);

        CooldownService cooldownService = Mockito.mock(CooldownService.class);
        when(plugin.getCooldownService()).thenReturn(cooldownService);

        SpawnAuthorizationService authService = Mockito.mock(SpawnAuthorizationService.class);
        this.teleportService = new SpawnTeleportService(plugin, authService);
    }

    @Test
    @DisplayName("Should dismount vehicles and eject passengers before async teleport")
    void testVehicleDismountBeforeTeleport() {
        when(player.isInsideVehicle()).thenReturn(true);
        Location destination = new Location(world, 100, 64, 100);

        teleportService.executeTeleport(player, destination, "Global Spawn");

        verify(player).leaveVehicle();
        verify(player).eject();
        verify(player).teleportAsync(destination);
    }
}
