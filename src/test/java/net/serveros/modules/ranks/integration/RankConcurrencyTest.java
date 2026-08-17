package net.serveros.modules.ranks.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.provider.RankProvider;
import net.serveros.modules.ranks.service.RankAuthorizationService;
import net.serveros.modules.ranks.service.RankService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class RankConcurrencyTest {

    @Test
    @DisplayName("Should handle high-concurrency rank cache queries and invalidations thread-safely")
    void testConcurrentRankCacheAccess() throws Exception {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        RankAuthorizationService authService = Mockito.mock(RankAuthorizationService.class);
        RankProvider provider = Mockito.mock(RankProvider.class);

        when(provider.getProviderName()).thenReturn("Internal");
        when(provider.getPlayerEffectiveRank(any())).thenAnswer(inv -> {
            UUID id = inv.getArgument(0);
            return CompletableFuture.completedFuture(
                    new EffectiveRank("Internal", "vip", "VIP", 100, "[VIP] ", "", Map.of(), false, 0)
            );
        });

        RankService service = new RankService(plugin, authService, provider);

        int threads = 16;
        int operationsPerThread = 1000;
        ExecutorService executor = Executors.newFixedThreadPool(threads);
        CountDownLatch latch = new CountDownLatch(threads);

        UUID testUuid = UUID.randomUUID();

        for (int i = 0; i < threads; i++) {
            final int threadIdx = i;
            executor.submit(() -> {
                try {
                    for (int j = 0; j < operationsPerThread; j++) {
                        if (threadIdx % 2 == 0) {
                            EffectiveRank eff = service.getPlayerEffectiveRank(testUuid).join();
                            assertThat(eff.primaryGroupId()).isEqualTo("vip");
                        } else {
                            service.invalidatePlayerCache(testUuid);
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        boolean finished = latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(finished).isTrue();
    }
}
