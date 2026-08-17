package net.serveros.modules.spawn.integration;

import io.papermc.paper.event.player.AsyncPlayerSpawnLocationEvent;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.message.MessageService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.spawn.listener.SpawnSpawnLocationListener;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SpawnInitialLocationTest {

    private ServerOSPlugin plugin;
    private SpawnService spawnService;
    private SpawnSpawnLocationListener listener;
    private World world;
    private UUID worldUuid;
    private Player player;
    private MessageService messageService;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        this.world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);
        this.worldUuid = UUID.randomUUID();

        when(plugin.getServer()).thenReturn(server);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("world")).thenReturn(world);

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("Newbie");
        when(player.getWorld()).thenReturn(world);

        LocationService locationService = Mockito.mock(LocationService.class);
        when(locationService.checkSafety(Mockito.any())).thenReturn(TeleportSafetyStatus.SAFE);
        when(locationService.isSafeLocation(Mockito.any())).thenReturn(true);
        when(plugin.getLocationService()).thenReturn(locationService);

        this.messageService = Mockito.mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        StorageService storageService = Mockito.mock(StorageService.class);
        when(storageService.saveData(Mockito.anyString(), Mockito.anyString(), Mockito.anyMap()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(plugin.getStorageService()).thenReturn(storageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getBoolean("spawn.first-join.enabled", true)).thenReturn(true);
        when(config.getBoolean("spawn.join.force-spawn-on-join", false)).thenReturn(false);
        when(config.getBoolean("spawn.first-join.send-welcome-message", true)).thenReturn(true);
        when(plugin.getConfigurationService()).thenReturn(configService);

        SpawnAuthorizationService authService = Mockito.mock(SpawnAuthorizationService.class);
        this.spawnService = new SpawnService(plugin, authService);
        this.listener = new SpawnSpawnLocationListener(plugin, spawnService);
    }

    @Test
    @DisplayName("New player joining should be routed to first-join spawn via AsyncPlayerSpawnLocationEvent")
    void testFirstJoinSpawnRouting() {
        Location firstJoinLoc = new Location(world, 50.0, 70.0, 50.0);
        spawnService.setFirstJoinSpawn(player, firstJoinLoc).join();

        Location initialLoc = new Location(world, 0.0, 64.0, 0.0);
        AsyncPlayerSpawnLocationEvent event = Mockito.mock(AsyncPlayerSpawnLocationEvent.class);
        when(event.isNewPlayer()).thenReturn(true);
        when(event.getSpawnLocation()).thenReturn(initialLoc);

        listener.onAsyncPlayerSpawnLocation(event);

        verify(event).setSpawnLocation(Mockito.argThat(loc ->
                loc.getX() == 50.0 && loc.getY() == 70.0 && loc.getZ() == 50.0
        ));
    }

    @Test
    @DisplayName("Returning player should not be routed when force-spawn-on-join is false")
    void testReturningPlayerUntouched() {
        Location firstJoinLoc = new Location(world, 50.0, 70.0, 50.0);
        spawnService.setFirstJoinSpawn(player, firstJoinLoc).join();

        Location initialLoc = new Location(world, 123.0, 64.0, 456.0);
        AsyncPlayerSpawnLocationEvent event = Mockito.mock(AsyncPlayerSpawnLocationEvent.class);
        when(event.isNewPlayer()).thenReturn(false);
        when(event.getSpawnLocation()).thenReturn(initialLoc);

        listener.onAsyncPlayerSpawnLocation(event);

        verify(event, never()).setSpawnLocation(Mockito.any());
    }

    @Test
    @DisplayName("PlayerJoinEvent should send first-join welcome message without teleporting")
    void testFirstJoinWelcomeMessage() {
        when(player.hasPlayedBefore()).thenReturn(false);
        PlayerJoinEvent joinEvent = new PlayerJoinEvent(player, net.kyori.adventure.text.Component.empty());

        listener.onPlayerJoin(joinEvent);

        verify(messageService).send(eq(player), eq("spawn.first-join.welcome"), Mockito.any());
        verify(player, never()).teleport(Mockito.any(Location.class));
        verify(player, never()).teleportAsync(Mockito.any(Location.class));
    }
}
