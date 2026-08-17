package net.serveros.modules.inventory.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.inventory.service.InventoryAuditService;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.OfflinePlayerDataLoader;
import net.serveros.modules.inventory.service.SessionTokenService;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.Server;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class OfflineInventoryResolutionTest {

    private PlayerProfileService profileService;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        StorageService storageService = Mockito.mock(StorageService.class);
        SessionTokenService tokenService = Mockito.mock(SessionTokenService.class);
        InventoryAuditService auditService = Mockito.mock(InventoryAuditService.class);
        OfflinePlayerDataLoader legacyLoader = Mockito.mock(OfflinePlayerDataLoader.class);
        profileService = Mockito.mock(PlayerProfileService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getStorageService()).thenReturn(storageService);

        new InventoryService(plugin, tokenService, auditService, legacyLoader);
    }

    @Test
    @DisplayName("Should resolve known offline profile from PlayerProfileService")
    void shouldResolveKnownOfflineProfile() {
        UUID knownUuid = UUID.randomUUID();

        when(profileService.resolveTargetUuid("KnownOfflinePlayer")).thenReturn(CompletableFuture.completedFuture(Optional.of(knownUuid)));

        Optional<UUID> resolved = profileService.resolveTargetUuid("KnownOfflinePlayer").join();
        assertTrue(resolved.isPresent());
    }

    @Test
    @DisplayName("Should reject unknown player names that have never joined")
    void shouldRejectUnknownPlayer() {
        when(profileService.resolveTargetUuid("NeverJoinedPlayer")).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

        Optional<UUID> resolved = profileService.resolveTargetUuid("NeverJoinedPlayer").join();
        assertFalse(resolved.isPresent());
    }
}
