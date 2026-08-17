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

class ScoreboardOwnershipLifecycleTest {

    private ScoreboardPlatformAdapter adapter;
    private ScoreboardSessionManager sessionManager;
    private Player player;
    private Scoreboard initialScoreboard;
    private Scoreboard ownedScoreboard;
    private Objective objective;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        this.adapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        this.sessionManager = new ScoreboardSessionManager(adapter);
        this.player = Mockito.mock(Player.class);
        this.initialScoreboard = Mockito.mock(Scoreboard.class);
        this.ownedScoreboard = Mockito.mock(Scoreboard.class);
        this.objective = Mockito.mock(Objective.class);

        this.uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOnline()).thenReturn(true);
        when(player.getScoreboard()).thenReturn(initialScoreboard);

        when(adapter.createScoreboard()).thenReturn(ownedScoreboard);
        when(adapter.registerSidebarObjective(eq(ownedScoreboard), any(), any())).thenReturn(objective);
    }

    @Test
    @DisplayName("Should execute complete acquisition and release lifecycle restoring previous scoreboard")
    void testLifecycle() {
        // 1. Acquisition
        ScoreboardSession session = sessionManager.acquireSession(player, "default");

        assertThat(session).isNotNull();
        assertThat(session.getState()).isEqualTo(ScoreboardOwnershipState.ACTIVE);
        assertThat(session.getPreviousScoreboard()).isSameAs(initialScoreboard);
        assertThat(session.getOwnedScoreboard()).isSameAs(ownedScoreboard);

        verify(adapter).setScoreboard(eq(player), eq(ownedScoreboard));

        // 2. Release & Restoration
        sessionManager.releaseSession(player, true);

        assertThat(session.getState()).isEqualTo(ScoreboardOwnershipState.RESTORED);
        verify(adapter).setScoreboard(eq(player), eq(initialScoreboard));
        verify(adapter).unregisterObjective(eq(objective));
    }
}
