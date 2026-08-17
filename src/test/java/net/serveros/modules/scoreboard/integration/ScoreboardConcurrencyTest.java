package net.serveros.modules.scoreboard.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import net.serveros.modules.scoreboard.service.ScoreboardPreferenceService;
import net.serveros.modules.scoreboard.service.ScoreboardService;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class ScoreboardConcurrencyTest {

    @Test
    @DisplayName("Should safely handle concurrent updates, invalidations, and toggles across multiple threads")
    void testConcurrentUpdates() throws Exception {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        ScoreboardPlatformAdapter adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        ScoreboardPreferenceService preferenceService = Mockito.mock(ScoreboardPreferenceService.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));

        Scoreboard mockScoreboard = Mockito.mock(Scoreboard.class);
        Objective mockObjective = Mockito.mock(Objective.class);
        when(adapter.createScoreboard()).thenReturn(mockScoreboard);
        when(adapter.registerSidebarObjective(any(), any(), any())).thenReturn(mockObjective);

        when(preferenceService.isScoreboardEnabled(any())).thenReturn(true);

        ScoreboardService service = new ScoreboardService(
                plugin,
                adapter,
                null,
                null,
                null,
                preferenceService,
                ScoreboardConfig.defaultDefaults()
        );

        int threadCount = 16;
        int opsPerThread = 200;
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
            when(mockPlayer.getScoreboard()).thenReturn(mockScoreboard);
            when(mockWorld.getName()).thenReturn("world");
            testPlayers[i] = mockPlayer;
        }

        for (int t = 0; t < threadCount; t++) {
            final int threadIdx = t;
            executor.submit(() -> {
                try {
                    Player p = testPlayers[threadIdx];
                    for (int i = 0; i < opsPerThread; i++) {
                        if (i % 2 == 0) {
                            service.updatePlayer(p, false);
                        } else {
                            service.getSessionManager().releaseSession(p, true);
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        boolean completed = latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(completed).isTrue();
    }
}
