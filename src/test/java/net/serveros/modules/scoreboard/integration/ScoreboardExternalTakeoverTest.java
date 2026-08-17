package net.serveros.modules.scoreboard.integration;

import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.ScoreboardOwnershipState;
import net.serveros.modules.scoreboard.model.ScoreboardSession;
import net.serveros.modules.scoreboard.model.ScoreboardTakeoverPolicy;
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

class ScoreboardExternalTakeoverTest {

    private ScoreboardPlatformAdapter adapter;
    private ScoreboardSessionManager sessionManager;
    private Player player;
    private Scoreboard ownedScoreboard;
    private Scoreboard externalScoreboard;
    private Objective objective;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.sessionManager = new ScoreboardSessionManager(adapter);
        this.player = Mockito.mock(Player.class);
        this.ownedScoreboard = Mockito.mock(Scoreboard.class);
        this.externalScoreboard = Mockito.mock(Scoreboard.class);
        this.objective = Mockito.mock(Objective.class);

        this.uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOnline()).thenReturn(true);
        when(player.getScoreboard()).thenReturn(ownedScoreboard);

        when(adapter.createScoreboard()).thenReturn(ownedScoreboard);
        when(adapter.registerSidebarObjective(any(), any(), any())).thenReturn(objective);
    }

    @Test
    @DisplayName("YIELD takeover policy should release session when external scoreboard is detected")
    void testYieldTakeover() {
        sessionManager.acquireSession(player, "default");

        // External plugin changes player's scoreboard
        when(player.getScoreboard()).thenReturn(externalScoreboard);

        sessionManager.checkExternalTakeover(player, ScoreboardTakeoverPolicy.YIELD);

        assertThat(sessionManager.getSession(uuid)).isNull();
    }

    @Test
    @DisplayName("RECLAIM takeover policy should re-apply owned scoreboard")
    void testReclaimTakeover() {
        ScoreboardSession session = sessionManager.acquireSession(player, "default");

        // External plugin changes player's scoreboard
        when(player.getScoreboard()).thenReturn(externalScoreboard);

        sessionManager.checkExternalTakeover(player, ScoreboardTakeoverPolicy.RECLAIM);

        verify(adapter, atLeast(2)).setScoreboard(eq(player), eq(ownedScoreboard));
    }
}
