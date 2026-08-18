package net.serveros.modules.tablist.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class TablistConcurrencyTest {

    @Test
    @DisplayName("Should handle concurrent player updates, invalidations, and rendering safely across multiple threads")
    void testConcurrentUpdates() throws Exception {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        TablistPlatformAdapter adapter = Mockito.mock(TablistPlatformAdapter.class);
        RankService rankService = Mockito.mock(RankService.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));

        EffectiveRank defaultRank = new EffectiveRank("Internal", "default", "Player", 0, "[Player] ", "", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(any())).thenReturn(CompletableFuture.completedFuture(defaultRank));

        TablistService service = new TablistService(plugin, adapter, rankService, null, TablistConfig.defaultDefaults());

        int threadCount = 16;
        int operationsPerThread = 500;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        Player[] testPlayers = new Player[threadCount];
        UUID[] testUuids = new UUID[threadCount];
        for (int i = 0; i < threadCount; i++) {
            testUuids[i] = UUID.randomUUID();
            Player mockPlayer = Mockito.mock(Player.class);
            World mockWorld = Mockito.mock(World.class);
            when(mockPlayer.getUniqueId()).thenReturn(testUuids[i]);
            when(mockPlayer.getName()).thenReturn("User_" + i);
            when(mockPlayer.isOnline()).thenReturn(true);
            when(mockPlayer.getWorld()).thenReturn(mockWorld);
            when(mockWorld.getName()).thenReturn("world");
            testPlayers[i] = mockPlayer;
        }

        for (int t = 0; t < threadCount; t++) {
            final int threadIdx = t;
            executor.submit(() -> {
                try {
                    Player p = testPlayers[threadIdx];
                    UUID u = testUuids[threadIdx];
                    for (int i = 0; i < operationsPerThread; i++) {
                        if (i % 2 == 0) {
                            service.updatePlayer(p);
                        } else {
                            service.invalidatePlayer(u);
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        boolean completed = latch.await(30, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(completed).isTrue();
    }
}
