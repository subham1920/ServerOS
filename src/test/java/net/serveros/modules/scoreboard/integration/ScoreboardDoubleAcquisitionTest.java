package net.serveros.modules.scoreboard.integration;

import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.ScoreboardOwnershipState;
import net.serveros.modules.scoreboard.model.ScoreboardSession;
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

class ScoreboardDoubleAcquisitionTest {

    private ScoreboardPlatformAdapter adapter;
    private ScoreboardSessionManager sessionManager;
    private Player player;
    private Scoreboard scoreboard;
    private Objective objective;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.sessionManager = new ScoreboardSessionManager(adapter);
        this.player = Mockito.mock(Player.class);
        this.scoreboard = Mockito.mock(Scoreboard.class);
        this.objective = Mockito.mock(Objective.class);

        this.uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOnline()).thenReturn(true);
        when(player.getScoreboard()).thenReturn(scoreboard);

        when(adapter.createScoreboard()).thenReturn(scoreboard);
        when(adapter.registerSidebarObjective(any(), any(), any())).thenReturn(objective);
    }

    @Test
    @DisplayName("Calling acquireSession twice should return the same active session")
    void testDoubleAcquisitionPrevention() {
        ScoreboardSession session1 = sessionManager.acquireSession(player, "default");
        ScoreboardSession session2 = sessionManager.acquireSession(player, "default");

        assertThat(session1).isSameAs(session2);
        verify(adapter, times(1)).createScoreboard();
    }

    @Test
    @DisplayName("Calling releaseSession twice should be safe and idempotent")
    void testDoubleReleasePrevention() {
        sessionManager.acquireSession(player, "default");

        sessionManager.releaseSession(player, true);
        sessionManager.releaseSession(player, true);

        verify(adapter, times(1)).unregisterObjective(eq(objective));
    }
}
