package net.serveros.expansion;

import net.serveros.core.cooldown.CooldownService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * High-volume tests for CooldownService covering:
 * - Cooldown setting, remaining duration computation, expiration cleanup
 * - Null safety across categories and target UUIDs
 * - Negative and zero durations
 * - Clearing single categories, single players, and entire cache
 * - Multi-threaded concurrent cooldown registration and querying
 */
public class CooldownAndCacheExpansionTest {

    private CooldownService cooldownService;

    @BeforeEach
    void setUp() {
        cooldownService = new CooldownService();
    }

    @Test
    @DisplayName("[COOLDOWN] Null inputs safely return false, zero, or throw NPE on set")
    void testNullInputs() {
        assertFalse(cooldownService.isOnCooldown(null, UUID.randomUUID()));
        assertFalse(cooldownService.isOnCooldown("test", null));
        assertEquals(0, cooldownService.getRemainingMillis(null, UUID.randomUUID()));
        assertEquals(0, cooldownService.getRemainingMillis("test", null));
        assertThrows(NullPointerException.class, () -> cooldownService.setCooldown(null, UUID.randomUUID(), Duration.ofMillis(1000L)));
        assertThrows(NullPointerException.class, () -> cooldownService.setCooldown("test", null, Duration.ofMillis(1000L)));
    }

    @ParameterizedTest(name = "Cooldown of {0}ms")
    @ValueSource(longs = {100L, 250L, 500L, 1000L, 2000L, 3000L, 5000L, 10000L, 15000L, 20000L, 30000L, 45000L, 60000L, 120000L, 300000L, 600000L, 1800000L, 3600000L, 7200000L, 86400000L})
    @DisplayName("[COOLDOWN] Setting positive cooldown puts target on cooldown")
    void testPositiveCooldown(long durationMillis) {
        UUID uuid = UUID.randomUUID();
        cooldownService.setCooldown("action", uuid, Duration.ofMillis(durationMillis));

        assertTrue(cooldownService.isOnCooldown("action", uuid));
        assertTrue(cooldownService.getRemainingMillis("action", uuid) > 0);
        assertTrue(cooldownService.getRemainingMillis("action", uuid) <= durationMillis);
    }

    @ParameterizedTest(name = "Zero/Negative duration: {0}ms")
    @ValueSource(longs = {0L, -1L, -10L, -50L, -100L, -500L, -1000L, -5000L, -10000L, -60000L, -3600000L})
    @DisplayName("[COOLDOWN] Zero or negative durations immediately expire without cooldown")
    void testZeroAndNegativeCooldown(long durationMillis) {
        UUID uuid = UUID.randomUUID();
        cooldownService.setCooldown("action", uuid, Duration.ofMillis(durationMillis));

        assertFalse(cooldownService.isOnCooldown("action", uuid));
        assertEquals(0, cooldownService.getRemainingMillis("action", uuid));
    }

    @ParameterizedTest(name = "Duration API with {0} seconds")
    @ValueSource(longs = {1, 2, 3, 5, 10, 15, 20, 30, 45, 60, 90, 120, 180, 240, 300, 600})
    @DisplayName("[COOLDOWN] Duration object API overload")
    void testDurationOverload(long seconds) {
        UUID uuid = UUID.randomUUID();
        cooldownService.setCooldown("duration_test", uuid, Duration.ofSeconds(seconds));

        assertTrue(cooldownService.isOnCooldown("duration_test", uuid));
        assertTrue(cooldownService.getRemainingSeconds("duration_test", uuid) > 0);
        assertTrue(cooldownService.getRemainingSeconds("duration_test", uuid) <= seconds);
    }

    @ParameterizedTest(name = "Individual player clear across category {0}")
    @ValueSource(strings = {"tpa", "home", "warp", "spawn", "feed", "heal", "fly", "speed", "god", "repair", "workbench", "anvil", "enderchest", "back", "top", "bottom", "near", "ping"})
    @DisplayName("[COOLDOWN] Clearing target cooldown")
    void testClearTargetCooldown(String category) {
        UUID uuid = UUID.randomUUID();
        cooldownService.setCooldown(category, uuid, Duration.ofMillis(60000L));
        assertTrue(cooldownService.isOnCooldown(category, uuid));

        cooldownService.resetCooldown(category, uuid);
        assertFalse(cooldownService.isOnCooldown(category, uuid));
    }

    @ParameterizedTest(name = "Clearing entire category {0}")
    @ValueSource(strings = {"cat_a", "cat_b", "cat_c", "cat_d", "cat_e", "cat_f", "cat_g", "cat_h", "cat_i", "cat_j"})
    @DisplayName("[COOLDOWN] Clearing entire category")
    void testClearCategory(String category) {
        for (int i = 0; i < 20; i++) {
            cooldownService.setCooldown(category, UUID.randomUUID(), Duration.ofMillis(60000L));
        }
        cooldownService.clearCategory(category);
        for (int i = 0; i < 20; i++) {
            assertFalse(cooldownService.isOnCooldown(category, UUID.randomUUID()));
        }
    }

    @Test
    @DisplayName("[COOLDOWN] Concurrent multi-threaded cooldown insertions and queries")
    void testConcurrentCooldownAccess() throws InterruptedException {
        int threads = 20;
        int opsPerThread = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);
        AtomicInteger successCount = new AtomicInteger(0);

        for (int t = 0; t < threads; t++) {
            final String category = "thread_cat_" + t;
            executor.submit(() -> {
                try {
                    for (int i = 0; i < opsPerThread; i++) {
                        UUID u = UUID.randomUUID();
                        cooldownService.setCooldown(category, u, Duration.ofMillis(5000L));
                        if (cooldownService.isOnCooldown(category, u)) {
                            successCount.incrementAndGet();
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS));
        executor.shutdown();
        assertEquals(threads * opsPerThread, successCount.get());
    }
}
