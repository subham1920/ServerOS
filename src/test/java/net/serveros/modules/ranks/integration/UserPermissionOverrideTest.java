package net.serveros.modules.ranks.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.ranks.service.UserPermissionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class UserPermissionOverrideTest {

    private StorageService storageService;
    private UserPermissionService service;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        this.storageService = Mockito.mock(StorageService.class);
        when(plugin.getStorageService()).thenReturn(storageService);
        when(storageService.saveData(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));
        when(storageService.loadData(any(), any())).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

        this.service = new UserPermissionService(plugin);
    }

    @Test
    @DisplayName("Should save, retrieve, and unset direct user permissions")
    void testDirectUserPermissions() {
        UUID player = UUID.randomUUID();

        service.setUserPermission(player, "serveros.custom.fly", true).join();
        service.setUserPermission(player, "serveros.danger.nuke", false).join();

        Map<String, Boolean> perms = service.getUserPermissions(player).join();
        assertThat(perms).containsEntry("serveros.custom.fly", true);
        assertThat(perms).containsEntry("serveros.danger.nuke", false);

        service.unsetUserPermission(player, "serveros.danger.nuke").join();
        Map<String, Boolean> afterUnset = service.getUserPermissions(player).join();
        assertThat(afterUnset).doesNotContainKey("serveros.danger.nuke");
    }
}
