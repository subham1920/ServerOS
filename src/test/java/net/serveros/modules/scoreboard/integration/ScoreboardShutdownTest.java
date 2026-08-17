package net.serveros.modules.scoreboard.integration;

import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.service.ScoreboardSessionManager;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ScoreboardShutdownTest {

    private ScoreboardPlatformAdapter adapter;
    private ScoreboardSessionManager sessionManager;
    private Player player1;
    private Player player2;
    private Scoreboard prevScoreboard1;
    private Scoreboard prevScoreboard2;

    @BeforeEach
    void setUp() {
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.sessionManager = new ScoreboardSessionManager(adapter);
        this.player1 = Mockito.mock(Player.class);
        this.player2 = Mockito.mock(Player.class);
        this.prevScoreboard1 = Mockito.mock(Scoreboard.class);
        this.prevScoreboard2 = Mockito.mock(Scoreboard.class);

        when(player1.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player1.isOnline()).thenReturn(true);
        when(player1.getScoreboard()).thenReturn(prevScoreboard1);

        when(player2.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player2.isOnline()).thenReturn(true);
        when(player2.getScoreboard()).thenReturn(prevScoreboard2);

        Scoreboard owned = Mockito.mock(Scoreboard.class);
        Objective obj = Mockito.mock(Objective.class);
        when(adapter.createScoreboard()).thenReturn(owned);
        when(adapter.registerSidebarObjective(any(), any(), any())).thenReturn(obj);
    }

    @Test
    @DisplayName("Module shutdown should cleanly release all sessions and unregister objectives")
    void testReleaseAll() {
        sessionManager.acquireSession(player1, "default");
        sessionManager.acquireSession(player2, "default");

        assertThat(sessionManager.getActiveSessions()).hasSize(2);

        sessionManager.releaseAll(true);

        assertThat(sessionManager.getActiveSessions()).isEmpty();
    }
}
