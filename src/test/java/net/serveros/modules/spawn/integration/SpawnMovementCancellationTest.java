package net.serveros.modules.spawn.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.message.MessageService;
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

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class SpawnMovementCancellationTest {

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

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("TestPlayer");
        when(player.isOnline()).thenReturn(true);
        when(player.getLocation()).thenReturn(new Location(world, 0.0, 64.0, 0.0, 0.0f, 0.0f));

        LocationService locationService = Mockito.mock(LocationService.class);
        when(locationService.checkSafety(Mockito.any())).thenReturn(TeleportSafetyStatus.SAFE);
        when(plugin.getLocationService()).thenReturn(locationService);

        MessageService messageService = Mockito.mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getInt("spawn.teleport.delay-seconds", 5)).thenReturn(5);
        when(config.getBoolean("spawn.teleport.cancel-on-movement", true)).thenReturn(true);
        when(config.getDouble("spawn.teleport.movement-threshold", 0.1)).thenReturn(0.1);
        when(config.getBoolean("spawn.teleport.cancel-on-damage", true)).thenReturn(true);
        when(plugin.getConfigurationService()).thenReturn(configService);

        SpawnAuthorizationService authService = Mockito.mock(SpawnAuthorizationService.class);
        this.teleportService = new SpawnTeleportService(plugin, authService);

        BukkitTask dummyTask = Mockito.mock(BukkitTask.class);
        when(scheduler.runTaskTimer(Mockito.any(), Mockito.any(Runnable.class), Mockito.anyLong(), Mockito.anyLong())).thenReturn(dummyTask);
    }

    @Test
    @DisplayName("Looking around (changing yaw/pitch) should NOT cancel warmup")
    void testYawPitchDoesNotCancelWarmup() {
        Location destination = new Location(world, 100, 64, 100);
        teleportService.startTeleport(player, destination, SpawnType.GLOBAL, "Global Spawn");
        assertTrue(teleportService.hasActiveWarmup(player.getUniqueId()));

        Location rotated = new Location(world, 0.0, 64.0, 0.0, 90.0f, 45.0f);
        teleportService.handlePlayerMove(player, rotated);

        assertTrue(teleportService.hasActiveWarmup(player.getUniqueId()));
    }

    @Test
    @DisplayName("Positional displacement exceeding threshold should cancel warmup")
    void testDisplacementCancelsWarmup() {
        Location destination = new Location(world, 100, 64, 100);
        teleportService.startTeleport(player, destination, SpawnType.GLOBAL, "Global Spawn");
        assertTrue(teleportService.hasActiveWarmup(player.getUniqueId()));

        Location moved = new Location(world, 0.5, 64.0, 0.0, 0.0f, 0.0f);
        teleportService.handlePlayerMove(player, moved);

        assertFalse(teleportService.hasActiveWarmup(player.getUniqueId()));
    }
}
