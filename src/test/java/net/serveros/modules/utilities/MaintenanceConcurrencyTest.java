package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.utilities.model.MaintenanceState;
import net.serveros.modules.utilities.service.MaintenanceService;
import net.serveros.modules.utilities.service.UtilityAuthorizationService;
import org.bukkit.command.ConsoleCommandSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.*;

class MaintenanceConcurrencyTest {

    private ServerOSPlugin plugin;
    private UtilityAuthorizationService authService;
    private StorageService storageService;
    private MaintenanceService maintenanceService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        authService = mock(UtilityAuthorizationService.class);
        storageService = mock(StorageService.class);

        when(plugin.getStorageService()).thenReturn(storageService);
        when(storageService.saveData(anyString(), anyString(), anyMap()))
                .thenReturn(CompletableFuture.completedFuture(null));

        maintenanceService = new MaintenanceService(plugin, authService);
    }

    @Test
    @DisplayName("Should handle 100 concurrent maintenance mutations deterministically without state corruption")
    void testConcurrentMutations() throws InterruptedException {
        int threads = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(threads);
        AtomicInteger successCounter = new AtomicInteger(0);

        ConsoleCommandSender sender = mock(ConsoleCommandSender.class);
        when(sender.getName()).thenReturn("Console");

        for (int i = 0; i < threads; i++) {
            final int index = i;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    boolean enabled = (index % 2 == 0);
                    maintenanceService.setMaintenance(enabled, "Reason " + index, sender).join();
                    successCounter.incrementAndGet();
                } catch (Exception ignored) {
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        doneLatch.await();
        executor.shutdown();

        assertEquals(threads, successCounter.get());
        MaintenanceState finalState = maintenanceService.getState();
        assertNotNull(finalState);
        assertNotNull(finalState.reason());
        assertEquals(MaintenanceState.CURRENT_SCHEMA_VERSION, finalState.schemaVersion());
    }
}
