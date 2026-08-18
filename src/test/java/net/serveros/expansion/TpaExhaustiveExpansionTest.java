package net.serveros.expansion;

import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaState;
import net.serveros.modules.tpa.model.TpaType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * High-volume tests for the TPA state machine and request domain models:
 * - Thread-safe compare-and-set state transitions (PENDING -> ACCEPTED / DENIED / CANCELLED / EXPIRED)
 * - Concurrent transition contention (only 1 thread can transition from PENDING)
 * - Expiration calculation and remaining time tracking
 * - Factory method initialization
 */
public class TpaExhaustiveExpansionTest {

    @ParameterizedTest(name = "TpaType: {0}")
    @EnumSource(TpaType.class)
    @DisplayName("[TPA-DOMAIN] Factory method creation with both NORMAL and HERE types")
    void testFactoryCreation(TpaType type) {
        UUID requester = UUID.randomUUID();
        UUID target = UUID.randomUUID();

        TpaRequest req = TpaRequest.create(requester, "Steve", target, "Alex", type, 60);

        assertNotNull(req.getRequestId());
        assertEquals(requester, req.getRequesterUuid());
        assertEquals("Steve", req.getRequesterName());
        assertEquals(target, req.getTargetUuid());
        assertEquals("Alex", req.getTargetName());
        assertEquals(type, req.getType());
        assertEquals(TpaState.PENDING, req.getState());
        assertFalse(req.isExpired());
        assertTrue(req.getRemainingSeconds() > 0);
    }

    @ParameterizedTest(name = "Transition PENDING -> {0}")
    @EnumSource(value = TpaState.class, names = {"ACCEPTED", "DENIED", "CANCELLED", "EXPIRED"})
    @DisplayName("[TPA-STATE] Valid atomic transitions from PENDING")
    void testValidTransitions(TpaState targetState) {
        TpaRequest req = TpaRequest.create(UUID.randomUUID(), "Steve", UUID.randomUUID(), "Alex", TpaType.TO_PLAYER, 60);

        assertTrue(req.transition(TpaState.PENDING, targetState));
        assertEquals(targetState, req.getState());

        // Subsequent transition from PENDING must fail
        assertFalse(req.transition(TpaState.PENDING, TpaState.ACCEPTED));
    }

    @Test
    @DisplayName("[TPA-CONCURRENCY] 50 concurrent threads race to transition single PENDING request - exactly 1 wins")
    void testConcurrentTransitionRace() throws InterruptedException {
        for (int round = 0; round < 50; round++) {
            TpaRequest req = TpaRequest.create(UUID.randomUUID(), "Steve", UUID.randomUUID(), "Alex", TpaType.TO_PLAYER, 60);

            int threads = 50;
            ExecutorService executor = Executors.newFixedThreadPool(threads);
            CountDownLatch startLatch = new CountDownLatch(1);
            CountDownLatch doneLatch = new CountDownLatch(threads);
            AtomicInteger acceptedCount = new AtomicInteger(0);

            for (int t = 0; t < threads; t++) {
                final int idx = t;
                executor.submit(() -> {
                    try {
                        startLatch.await();
                        TpaState target = (idx % 2 == 0) ? TpaState.ACCEPTED : TpaState.DENIED;
                        if (req.transition(TpaState.PENDING, target)) {
                            acceptedCount.incrementAndGet();
                        }
                    } catch (Exception ignored) {
                    } finally {
                        doneLatch.countDown();
                    }
                });
            }

            startLatch.countDown();
            assertTrue(doneLatch.await(5, TimeUnit.SECONDS));
            executor.shutdown();

            assertEquals(1, acceptedCount.get(), "Exactly one thread must successfully transition the CAS state machine");
            assertNotEquals(TpaState.PENDING, req.getState());
        }
    }

    @ParameterizedTest(name = "Timeout: {0}s")
    @ValueSource(ints = {5, 10, 15, 20, 25, 30, 45, 60, 90, 120, 180, 240, 300})
    @DisplayName("[TPA-DOMAIN] Request remaining seconds matches configured timeout")
    void testTimeoutPrecision(int timeoutSec) {
        TpaRequest req = TpaRequest.create(UUID.randomUUID(), "Steve", UUID.randomUUID(), "Alex", TpaType.TO_PLAYER, timeoutSec);
        assertTrue(req.getRemainingSeconds() <= timeoutSec && req.getRemainingSeconds() >= timeoutSec - 1);
    }

    record CasTransitionCase(TpaState initial, TpaState expected, TpaState target, boolean shouldSucceed) {}

    static Stream<CasTransitionCase> casTransitionCases() {
        List<CasTransitionCase> cases = new ArrayList<>();
        for (TpaState initial : TpaState.values()) {
            for (TpaState expected : TpaState.values()) {
                for (TpaState target : TpaState.values()) {
                    boolean shouldSucceed = (initial == expected);
                    cases.add(new CasTransitionCase(initial, expected, target, shouldSucceed));
                }
            }
        }
        return cases.stream();
    }

    @ParameterizedTest(name = "Initial: {0} Expected: {1} Target: {2}")
    @MethodSource("casTransitionCases")
    @DisplayName("[TPA-STATE] Compare-And-Set atomic state transition matrix")
    void testCasTransitions(CasTransitionCase testCase) {
        TpaRequest req = TpaRequest.create(UUID.randomUUID(), "Steve", UUID.randomUUID(), "Alex", TpaType.TO_PLAYER, 60);
        if (testCase.initial() != TpaState.PENDING) {
            req.transition(TpaState.PENDING, testCase.initial());
        }

        boolean result = req.transition(testCase.expected(), testCase.target());
        assertEquals(testCase.shouldSucceed(), result);
        if (testCase.shouldSucceed()) {
            assertEquals(testCase.target(), req.getState());
        }
    }

    @ParameterizedTest(name = "Expired request after {0}ms")
    @ValueSource(longs = {-1000L, -5000L, -10000L, -20000L, -30000L, -60000L, -120000L, -3600000L})
    @DisplayName("[TPA-DOMAIN] Negative duration requests are marked expired immediately")
    void testImmediateExpiration(long offsetMillis) {
        long now = System.currentTimeMillis();
        TpaRequest req = new TpaRequest(UUID.randomUUID(), UUID.randomUUID(), "Steve", UUID.randomUUID(), "Alex", TpaType.TO_PLAYER, now, now + offsetMillis);

        assertTrue(req.isExpired());
        assertEquals(0, req.getRemainingSeconds());
    }
}
