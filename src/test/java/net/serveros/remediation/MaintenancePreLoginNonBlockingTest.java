package net.serveros.remediation;

import net.serveros.ServerOSPlugin;
import net.serveros.core.module.ModuleManager;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.utilities.service.MaintenanceService;
import net.serveros.modules.utilities.service.UtilityAuthorizationService;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Regression Test Suite for BUG-P16-004: Non-Blocking Maintenance Pre-Login Permission Checks.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class MaintenancePreLoginNonBlockingTest {

    private ServerOSPlugin plugin;
    private Server server;
    private ModuleManager moduleManager;
    private RanksModule ranksModule;
    private RankService rankService;
    private StorageService storageService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        moduleManager = mock(ModuleManager.class);
        ranksModule = mock(RanksModule.class);
        rankService = mock(RankService.class);
        storageService = mock(StorageService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getStorageService()).thenReturn(storageService);
        when(plugin.getModuleManager()).thenReturn(moduleManager);
        when(moduleManager.getModule("ranks")).thenReturn(Optional.of(ranksModule));
        when(ranksModule.getRankService()).thenReturn(rankService);
    }

    @Test
    @DisplayName("[INTEGRATION] 100 concurrent pre-login permission checks execute synchronously without thread starvation")
    void testConcurrentPreLoginPermissionChecks() throws InterruptedException {
        UtilityAuthorizationService auth = new UtilityAuthorizationService(plugin);
        MaintenanceService maintenanceService = new MaintenanceService(plugin, auth);

        OfflinePlayer offlinePlayer = mock(OfflinePlayer.class);
        when(offlinePlayer.isOp()).thenReturn(false);
        when(server.getOfflinePlayer(any(UUID.class))).thenReturn(offlinePlayer);

        // Synchronous non-blocking rank permission check
        when(rankService.hasPermission(any(UUID.class), eq("serveros.utilities.maintenance.bypass"))).thenReturn(true);

        int loginCount = 100;
        ExecutorService executor = Executors.newFixedThreadPool(16);
        CountDownLatch latch = new CountDownLatch(loginCount);
        AtomicInteger allowedLogins = new AtomicInteger(0);

        for (int i = 0; i < loginCount; i++) {
            UUID testUuid = UUID.randomUUID();
            executor.submit(() -> {
                try {
                    boolean canBypass = maintenanceService.canBypassMaintenance(testUuid);
                    if (canBypass) {
                        allowedLogins.incrementAndGet();
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS), "All 100 pre-login checks must complete within 5 seconds");
        assertEquals(loginCount, allowedLogins.get());

        // Zero async futures were joined
        verify(rankService, never()).getEffectivePermissions(any());
        verify(rankService, atLeast(100)).hasPermission(any(UUID.class), eq("serveros.utilities.maintenance.bypass"));

        executor.shutdown();
    }
}
