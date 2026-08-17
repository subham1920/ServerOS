package net.serveros.modules.tpa.integration;

import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaState;
import net.serveros.modules.tpa.model.TpaType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TpaServiceConcurrencyTest {

    @Test
    @DisplayName("Should ensure exactly one thread wins the state transition among 100 racing threads")
    void shouldEnsureExactlyOneWinnerInRaceCondition() throws InterruptedException, ExecutionException {
        int threadCount = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CyclicBarrier barrier = new CyclicBarrier(threadCount);

        TpaRequest request = TpaRequest.create(UUID.randomUUID(), "Alice", UUID.randomUUID(), "Bob", TpaType.TO_PLAYER, 120);

        AtomicInteger acceptSuccesses = new AtomicInteger(0);
        AtomicInteger denySuccesses = new AtomicInteger(0);
        AtomicInteger cancelSuccesses = new AtomicInteger(0);
        AtomicInteger expireSuccesses = new AtomicInteger(0);

        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            tasks.add(() -> {
                barrier.await(); // Synchronize thread start
                if (index % 4 == 0) {
                    if (request.transition(TpaState.PENDING, TpaState.ACCEPTED)) {
                        acceptSuccesses.incrementAndGet();
                    }
                } else if (index % 4 == 1) {
                    if (request.transition(TpaState.PENDING, TpaState.DENIED)) {
                        denySuccesses.incrementAndGet();
                    }
                } else if (index % 4 == 2) {
                    if (request.transition(TpaState.PENDING, TpaState.CANCELLED)) {
                        cancelSuccesses.incrementAndGet();
                    }
                } else {
                    if (request.transition(TpaState.PENDING, TpaState.EXPIRED)) {
                        expireSuccesses.incrementAndGet();
                    }
                }
                return null;
            });
        }

        List<Future<Void>> futures = executor.invokeAll(tasks);
        for (Future<Void> future : futures) {
            future.get();
        }
        executor.shutdown();

        int totalWinners = acceptSuccesses.get() + denySuccesses.get() + cancelSuccesses.get() + expireSuccesses.get();
        assertEquals(1, totalWinners, "Exactly one terminal transition should succeed");
        assertTrue(request.getState().isTerminal());
    }

    @Test
    @DisplayName("Should handle 5,000 concurrent requests without contention bottlenecks")
    void shouldHandleHighThroughputConcurrentRequests() throws InterruptedException {
        int requestCount = 5000;
        ExecutorService executor = Executors.newFixedThreadPool(16);
        CountDownLatch latch = new CountDownLatch(requestCount);

        ConcurrentHashMap<UUID, TpaRequest> map = new ConcurrentHashMap<>();

        for (int i = 0; i < requestCount; i++) {
            executor.submit(() -> {
                try {
                    TpaRequest req = TpaRequest.create(UUID.randomUUID(), "Alice", UUID.randomUUID(), "Bob", TpaType.TO_PLAYER, 120);
                    map.put(req.getRequestId(), req);
                    req.transition(TpaState.PENDING, TpaState.ACCEPTED);
                } finally {
                    latch.countDown();
                }
            });
        }

        assertTrue(latch.await(10, TimeUnit.SECONDS), "High throughput requests should complete within 10s");
        assertEquals(requestCount, map.size());
        executor.shutdown();
    }
}
