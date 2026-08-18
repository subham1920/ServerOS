package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.utilities.model.MaintenanceState;
import net.serveros.modules.utilities.service.MaintenanceService;
import net.serveros.modules.utilities.service.UtilityAuthorizationService;
import org.bukkit.command.ConsoleCommandSender;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Multi-Thread Concurrency and Race Condition Stress Tests.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class ConcurrencyRaceConditionTest {

    @Test
    @DisplayName("[INTEGRATION] 100 concurrent threads mutating maintenance state execute without state corruption")
    void testConcurrentMaintenanceMutations() throws InterruptedException {
        ServerOSPlugin plugin = mock(ServerOSPlugin.class);
        StorageService storage = mock(StorageService.class);
        UtilityAuthorizationService auth = mock(UtilityAuthorizationService.class);
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);

        when(plugin.getStorageService()).thenReturn(storage);
        when(storage.saveData(anyString(), anyString(), any())).thenReturn(java.util.concurrent.CompletableFuture.completedFuture(null));
        when(auth.hasPermission(any(org.bukkit.command.CommandSender.class), anyString())).thenReturn(true);

        MaintenanceService service = new MaintenanceService(plugin, auth);

        int threadCount = 100;
        ExecutorService executor = Executors.newFixedThreadPool(16);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            final boolean state = (i % 2 == 0);
            final String reason = "Reason " + i;
            executor.submit(() -> {
                try {
                    service.setMaintenance(state, reason, console);
                    successCount.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All 100 mutation threads must finish within 5 seconds");
        assertEquals(threadCount, successCount.get());

        // Final state is valid and non-null
        MaintenanceState finalState = service.getState();
        assertNotNull(finalState);
        assertNotNull(finalState.reason());

        executor.shutdown();
    }
}
