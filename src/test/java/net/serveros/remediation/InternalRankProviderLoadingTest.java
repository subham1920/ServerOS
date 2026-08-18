package net.serveros.remediation;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.provider.InternalRankProvider;
import net.serveros.modules.ranks.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Regression Test Suite for BUG-P16-001: InternalRankProvider Asynchronous Rank Loading & Initialization.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class InternalRankProviderLoadingTest {

    private ServerOSPlugin plugin;
    private StorageService storageService;
    private InternalPermissionEngine permissionEngine;
    private RankInheritanceEngine inheritanceEngine;
    private RankExpirationService expirationService;
    private RankAuditService auditService;
    private UserPermissionService userPermissionService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        storageService = mock(StorageService.class);
        permissionEngine = mock(InternalPermissionEngine.class);
        inheritanceEngine = mock(RankInheritanceEngine.class);
        expirationService = mock(RankExpirationService.class);
        auditService = mock(RankAuditService.class);
        userPermissionService = mock(UserPermissionService.class);

        when(plugin.getStorageService()).thenReturn(storageService);
    }

    @Test
    @DisplayName("[INTEGRATION] Existing customized default rank survives restart without being overwritten")
    void testExistingDefaultRankSurvivesRestart() {
        Rank customDefault = new Rank(
                "default",
                "Member",
                "[Member] ",
                " [LVL 1]",
                10,
                "<green>",
                Set.of(),
                Map.of("serveros.chat.color", true),
                true,
                1000L,
                2000L
        );

        when(storageService.listKeys("ranks")).thenReturn(CompletableFuture.completedFuture(List.of("default")));
        when(storageService.loadData("ranks", "default")).thenReturn(
                CompletableFuture.supplyAsync(() -> {
                    try {
                        Thread.sleep(50); // Simulate disk I/O latency
                    } catch (InterruptedException ignored) {}
                    return Optional.of(customDefault.serialize());
                })
        );

        InternalRankProvider provider = new InternalRankProvider(
                plugin, permissionEngine, inheritanceEngine, expirationService, auditService, userPermissionService
        );

        provider.init().join();

        Optional<Rank> loaded = provider.getRank("default").join();
        assertTrue(loaded.isPresent());
        assertEquals("Member", loaded.get().displayName());
        assertEquals("[Member] ", loaded.get().prefix());
        assertEquals(" [LVL 1]", loaded.get().suffix());
        assertEquals(10, loaded.get().weight());

        // Verify storageService.saveData was NEVER called to overwrite
        verify(storageService, never()).saveData(eq("ranks"), eq("default"), any());
    }

    @Test
    @DisplayName("[INTEGRATION] Multiple custom ranks load completely before init finishes")
    void testMultipleCustomRanksLoadedBeforeInitFinishes() {
        Rank admin = new Rank("admin", "Admin", "[Admin] ", "", 100, "<red>", Set.of(), Map.of(), false, 1L, 1L);
        Rank mod = new Rank("mod", "Mod", "[Mod] ", "", 50, "<yellow>", Set.of(), Map.of(), false, 1L, 1L);
        Rank vip = new Rank("vip", "VIP", "[VIP] ", "", 20, "<gold>", Set.of(), Map.of(), false, 1L, 1L);

        when(storageService.listKeys("ranks")).thenReturn(CompletableFuture.completedFuture(List.of("admin", "mod", "vip")));
        when(storageService.loadData("ranks", "admin")).thenReturn(CompletableFuture.supplyAsync(() -> Optional.of(admin.serialize())));
        when(storageService.loadData("ranks", "mod")).thenReturn(CompletableFuture.supplyAsync(() -> Optional.of(mod.serialize())));
        when(storageService.loadData("ranks", "vip")).thenReturn(CompletableFuture.supplyAsync(() -> Optional.of(vip.serialize())));

        InternalRankProvider provider = new InternalRankProvider(
                plugin, permissionEngine, inheritanceEngine, expirationService, auditService, userPermissionService
        );

        provider.init().join();

        List<Rank> all = provider.getRanks().join();
        assertEquals(3, all.size());
        assertTrue(provider.getRank("admin").join().isPresent());
        assertTrue(provider.getRank("mod").join().isPresent());
        assertTrue(provider.getRank("vip").join().isPresent());
    }

    @Test
    @DisplayName("[INTEGRATION] Empty storage correctly creates and persists default rank")
    void testEmptyStorageCreatesDefaultRank() {
        when(storageService.listKeys("ranks")).thenReturn(CompletableFuture.completedFuture(Collections.emptyList()));
        when(storageService.saveData(eq("ranks"), eq("default"), any())).thenReturn(CompletableFuture.completedFuture(null));

        InternalRankProvider provider = new InternalRankProvider(
                plugin, permissionEngine, inheritanceEngine, expirationService, auditService, userPermissionService
        );

        provider.init().join();

        Optional<Rank> def = provider.getRank("default").join();
        assertTrue(def.isPresent());
        assertEquals("default", def.get().id());
        assertTrue(def.get().isDefault());

        verify(storageService, times(1)).saveData(eq("ranks"), eq("default"), any());
    }

    @Test
    @DisplayName("[INTEGRATION] Concurrent initialization cannot create duplicate defaults")
    void testConcurrentInitSafety() throws InterruptedException {
        when(storageService.listKeys("ranks")).thenReturn(CompletableFuture.completedFuture(Collections.emptyList()));
        when(storageService.saveData(eq("ranks"), eq("default"), any())).thenReturn(CompletableFuture.completedFuture(null));

        InternalRankProvider provider = new InternalRankProvider(
                plugin, permissionEngine, inheritanceEngine, expirationService, auditService, userPermissionService
        );

        int threadCount = 10;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        AtomicInteger completed = new AtomicInteger(0);

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    provider.init().join();
                    completed.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(5, TimeUnit.SECONDS));
        assertEquals(threadCount, completed.get());
        assertEquals(1, provider.getRanks().join().size());

        executor.shutdown();
    }
}
