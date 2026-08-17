package net.serveros.modules.players.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class OfflinePlayerResolutionTest {

    private ServerOSPlugin plugin;
    private StorageService storageService;
    private Server server;
    private PlayerProfileService profileService;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        storageService = Mockito.mock(StorageService.class);
        server = Mockito.mock(Server.class);

        when(plugin.getStorageService()).thenReturn(storageService);
        when(plugin.getServer()).thenReturn(server);

        profileService = new PlayerProfileService(plugin);
    }

    @Test
    @DisplayName("Should resolve online player by exact name")
    void shouldResolveOnlinePlayer() throws ExecutionException, InterruptedException {
        UUID onlineUuid = UUID.randomUUID();
        Player onlinePlayer = Mockito.mock(Player.class);
        when(onlinePlayer.getUniqueId()).thenReturn(onlineUuid);
        when(onlinePlayer.getName()).thenReturn("OnlinePlayer");
        when(server.getPlayerExact("OnlinePlayer")).thenReturn(onlinePlayer);

        Optional<UUID> resolved = profileService.resolveTargetUuid("OnlinePlayer").get();
        assertTrue(resolved.isPresent());
        assertEquals(onlineUuid, resolved.get());
    }

    @Test
    @DisplayName("Should resolve valid UUID string input directly")
    void shouldResolveDirectUuid() throws ExecutionException, InterruptedException {
        UUID randomUuid = UUID.randomUUID();
        Optional<UUID> resolved = profileService.resolveTargetUuid(randomUuid.toString()).get();
        assertTrue(resolved.isPresent());
        assertEquals(randomUuid, resolved.get());
    }

    @Test
    @DisplayName("Should reject unknown player names who have never joined")
    void shouldRejectUnknownPlayer() throws ExecutionException, InterruptedException {
        when(server.getPlayerExact("UnknownGuy")).thenReturn(null);

        Optional<UUID> resolved = profileService.resolveTargetUuid("UnknownGuy").get();
        assertTrue(resolved.isEmpty());
    }
}
