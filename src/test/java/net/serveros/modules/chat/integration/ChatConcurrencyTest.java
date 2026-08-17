package net.serveros.modules.chat.integration;

import net.serveros.core.storage.StorageService;
import net.serveros.modules.chat.model.ChatCapsAction;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ChatAntiSpamService;
import net.serveros.modules.chat.service.ChatAntiSpamService.SpamCheckResult;
import net.serveros.modules.chat.service.ChatPreferencesService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatConcurrencyTest {

    @Test
    @DisplayName("Should handle 1,000 concurrent spam checks across 16 threads safely")
    void testConcurrentAntiSpam() throws Exception {
        ChatAntiSpamService service = new ChatAntiSpamService();
        ChatConfig config = new ChatConfig(
                true, "", java.util.Map.of(), false, java.util.List.of(), "",
                false, "", false, "", 1f, 1f, false, "",
                true, 0L, false, 10,
                false, 6, 70, ChatCapsAction.BLOCK,
                256, false, 100.0, "", true
        );

        int threadCount = 16;
        int operationsPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        List<Future<Integer>> futures = new ArrayList<>();

        for (int i = 0; i < threadCount; i++) {
            UUID playerUuid = UUID.randomUUID();
            Player player = mock(Player.class);
            when(player.getUniqueId()).thenReturn(playerUuid);
            when(player.hasPermission("serveros.chat.spam.bypass")).thenReturn(false);

            futures.add(executor.submit(() -> {
                latch.countDown();
                latch.await();
                int passed = 0;
                for (int j = 0; j < operationsPerThread; j++) {
                    SpamCheckResult res = service.checkMessage(player, "Msg " + j, config);
                    if (res == SpamCheckResult.PASSED) {
                        passed++;
                    }
                }
                return passed;
            }));
        }

        int totalPassed = 0;
        for (Future<Integer> f : futures) {
            totalPassed += f.get(5, TimeUnit.SECONDS);
        }

        executor.shutdown();
        assertThat(totalPassed).isEqualTo(threadCount * operationsPerThread);
    }

    @Test
    @DisplayName("Should handle concurrent player preference updates safely")
    void testConcurrentPreferences() throws Exception {
        StorageService storage = mock(StorageService.class);
        when(storage.saveData(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));
        ChatPreferencesService service = new ChatPreferencesService(storage);

        int threadCount = 8;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);
        List<Future<?>> futures = new ArrayList<>();

        UUID uuid = UUID.randomUUID();

        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            futures.add(executor.submit(() -> {
                latch.countDown();
                latch.await();
                for (int j = 0; j < 50; j++) {
                    service.setActiveChannel(uuid, (index % 2 == 0) ? ChatChannel.GLOBAL : ChatChannel.LOCAL);
                    service.ignorePlayer(uuid, UUID.randomUUID());
                }
                return null;
            }));
        }

        for (Future<?> f : futures) {
            f.get(5, TimeUnit.SECONDS);
        }

        executor.shutdown();
        assertThat(service.getPreferences(uuid).ignoredPlayers()).isNotEmpty();
    }
}
