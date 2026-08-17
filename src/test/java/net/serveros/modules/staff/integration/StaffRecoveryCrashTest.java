package net.serveros.modules.staff.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.staff.model.StaffModeState;
import net.serveros.modules.staff.model.StaffSession;
import net.serveros.modules.staff.service.StaffRecoveryService;
import org.bukkit.GameMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StaffRecoveryCrashTest {

    private StorageService storageService;
    private StaffRecoveryService recoveryService;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        storageService = Mockito.mock(StorageService.class);
        when(plugin.getStorageService()).thenReturn(storageService);

        recoveryService = new StaffRecoveryService(plugin);
    }

    @Test
    @DisplayName("Should persist recovery record and reload correctly upon simulated reconnect/crash")
    void shouldPersistAndLoadRecovery() {
        UUID staffUuid = UUID.randomUUID();
        UUID sessionUuid = UUID.randomUUID();

        StaffSession session = new StaffSession(
                staffUuid,
                sessionUuid,
                1,
                System.currentTimeMillis(),
                "1.0.0",
                StaffModeState.ENABLED,
                new byte[]{1, 2},
                new byte[]{3, 4},
                new byte[]{5},
                GameMode.SURVIVAL,
                null,
                "world",
                0, 64, 0, 0, 0,
                20.0, 20, 20.0f, 0.0f, 0,
                false, false, 0, 0.0f,
                false, false, null
        );

        when(storageService.saveData(eq("staff-sessions"), eq(staffUuid.toString()), any()))
                .thenReturn(CompletableFuture.completedFuture(null));
        when(storageService.loadData(eq("staff-sessions"), eq(staffUuid.toString())))
                .thenReturn(CompletableFuture.completedFuture(Optional.of(session.serialize())));

        recoveryService.persistSession(session).join();
        verify(storageService).saveData(eq("staff-sessions"), eq(staffUuid.toString()), any());

        Optional<StaffSession> loaded = recoveryService.loadSession(staffUuid).join();
        assertTrue(loaded.isPresent());
        assertEquals(staffUuid, loaded.get().playerUuid());
        assertEquals(sessionUuid, loaded.get().sessionUuid());
    }
}
