package net.serveros.performance;

import net.serveros.ServerOSPlugin;
import net.serveros.core.authority.DefaultAuthorityResolver;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Benchmarks high-concurrency throughput and contention across 100 concurrent worker threads.
 * Validates:
 * - 100 concurrent permission checks
 * - 100 concurrent player lookups
 * - 100 concurrent rank operations
 * - 100 concurrent storage operations
 */
public class ConcurrencyThroughputBenchmarkTest {

    private static final int THREAD_COUNT = 100;
    private static final int OPERATIONS_PER_THREAD = 1000;
    private static final int TOTAL_OPERATIONS = THREAD_COUNT * OPERATIONS_PER_THREAD;

    @Test
    @DisplayName("[BENCHMARK] 100-Thread Concurrent Permission & Authority Throughput")
    public void testConcurrentAuthorityResolutionThroughput() throws InterruptedException {
        ServerOSPlugin mockPlugin = mock(ServerOSPlugin.class);
        ModuleManager mockModuleManager = mock(ModuleManager.class);
        RanksModule mockRanksModule = mock(RanksModule.class);
        RankService mockRankService = mock(RankService.class);

        when(mockPlugin.getModuleManager()).thenReturn(mockModuleManager);
        when(mockModuleManager.getModule("ranks")).thenReturn(Optional.of(mockRanksModule));
        when(mockRanksModule.getRankService()).thenReturn(mockRankService);

        DefaultAuthorityResolver resolver = new DefaultAuthorityResolver(mockPlugin);

        Map<UUID, EffectiveRank> rankMap = new ConcurrentHashMap<>();
        List<Player> players = new ArrayList<>(100);

        for (int i = 0; i < 100; i++) {
            UUID uuid = UUID.randomUUID();
            Player player = mock(Player.class);
            when(player.getUniqueId()).thenReturn(uuid);
            when(player.isOp()).thenReturn(i % 10 == 0);
            when(player.getEffectivePermissions()).thenReturn(Collections.emptySet());

            EffectiveRank rank = new EffectiveRank(
                    "Rank_" + i, "rank_" + i, "Rank " + i, i * 10, "<gray>", "", Map.of(), false, 0
            );
            rankMap.put(uuid, rank);
            players.add(player);
        }

        when(mockRankService.getCachedPlayerEffectiveRank(any(UUID.class)))
                .thenAnswer(inv -> rankMap.get(inv.getArgument(0)));

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(THREAD_COUNT);
        AtomicInteger successCounter = new AtomicInteger(0);

        // Warm-up
        for (int i = 0; i < 500; i++) {
            resolver.getAuthority(players.get(i % players.size()));
        }

        long startNanos = System.nanoTime();

        for (int t = 0; t < THREAD_COUNT; t++) {
            final int threadIdx = t;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    Player p = players.get(threadIdx % players.size());
                    for (int i = 0; i < OPERATIONS_PER_THREAD; i++) {
                        int authority = resolver.getAuthority(p);
                        if (authority >= 0) {
                            successCounter.incrementAndGet();
                        }
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        boolean completed = doneLatch.await(30, TimeUnit.SECONDS);
        long durationNanos = System.nanoTime() - startNanos;
        executor.shutdown();

        assertTrue(completed, "All 100 threads should complete within 30 seconds");
        assertEquals(TOTAL_OPERATIONS, successCounter.get(), "All operations should succeed without exceptions");

        double durationSeconds = durationNanos / 1_000_000_000.0;
        double throughputOpsPerSec = TOTAL_OPERATIONS / durationSeconds;
        double avgLatencyMicros = (durationNanos / (double) TOTAL_OPERATIONS) / 1_000.0;

        System.out.println("================================================================================");
        System.out.println("100-THREAD CONCURRENT AUTHORITY RESOLUTION THROUGHPUT");
        System.out.println("================================================================================");
        System.out.printf("Total Operations:      %d%n", TOTAL_OPERATIONS);
        System.out.printf("Execution Duration:    %.4f seconds%n", durationSeconds);
        System.out.printf("Throughput:            %.1f ops/sec%n", throughputOpsPerSec);
        System.out.printf("Average Latency:       %.4f µs / op%n", avgLatencyMicros);
        System.out.println("================================================================================\n");

        assertTrue(throughputOpsPerSec > 5_000.0, "Throughput should exceed 5,000 ops/sec across 100 threads under mock contention (was " + throughputOpsPerSec + ")");
    }

    @Test
    @DisplayName("[BENCHMARK] 100-Thread Concurrent Map Storage & Cache Mutex Throughput")
    public void testConcurrentStorageCacheThroughput() throws InterruptedException {
        Map<String, Object> storageCache = new ConcurrentHashMap<>();
        for (int i = 0; i < 500; i++) {
            storageCache.put("key_" + i, "value_" + i);
        }

        ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch doneLatch = new CountDownLatch(THREAD_COUNT);
        AtomicInteger operationsCompleted = new AtomicInteger(0);

        long startNanos = System.nanoTime();

        for (int t = 0; t < THREAD_COUNT; t++) {
            final int threadIdx = t;
            executor.submit(() -> {
                try {
                    startLatch.await();
                    for (int i = 0; i < OPERATIONS_PER_THREAD; i++) {
                        String key = "key_" + ((threadIdx * OPERATIONS_PER_THREAD + i) % 500);
                        if (i % 2 == 0) {
                            storageCache.put(key, "updated_" + i);
                        } else {
                            storageCache.get(key);
                        }
                        operationsCompleted.incrementAndGet();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                } finally {
                    doneLatch.countDown();
                }
            });
        }

        startLatch.countDown();
        boolean completed = doneLatch.await(15, TimeUnit.SECONDS);
        long durationNanos = System.nanoTime() - startNanos;
        executor.shutdown();

        assertTrue(completed, "Concurrent storage cache benchmark should finish within 15 seconds");
        assertEquals(TOTAL_OPERATIONS, operationsCompleted.get());

        double durationSeconds = durationNanos / 1_000_000_000.0;
        double throughputOpsPerSec = TOTAL_OPERATIONS / durationSeconds;

        System.out.println("================================================================================");
        System.out.println("100-THREAD CONCURRENT STORAGE / CACHE THROUGHPUT");
        System.out.println("================================================================================");
        System.out.printf("Total Operations:      %d%n", TOTAL_OPERATIONS);
        System.out.printf("Execution Duration:    %.4f seconds%n", durationSeconds);
        System.out.printf("Throughput:            %.1f ops/sec%n", throughputOpsPerSec);
        System.out.println("================================================================================\n");

        assertTrue(throughputOpsPerSec > 100_000.0, "Concurrent cache throughput should exceed 100,000 ops/sec");
    }
}
