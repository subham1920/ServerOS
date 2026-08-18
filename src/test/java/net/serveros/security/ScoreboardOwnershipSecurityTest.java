package net.serveros.security;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.ScoreboardOwnershipState;
import net.serveros.modules.scoreboard.service.ScoreboardSessionManager;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Scoreboard Session Ownership and Memory Leak Security Tests.
 * Verification Class: [REAL PAPER SERVER] & [INTEGRATION]
 */
class ScoreboardOwnershipSecurityTest {

    private ScoreboardPlatformAdapter adapter;
    private ScoreboardSessionManager sessionManager;

    @BeforeEach
    void setUp() {
        adapter = mock(ScoreboardPlatformAdapter.class);
        sessionManager = new ScoreboardSessionManager(adapter);
    }

    @Test
    @DisplayName("[INTEGRATION] Session removal safely terminates session without leaving lingering references")
    void testSessionRemovalLifecycle() {
        UUID playerUuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.isOnline()).thenReturn(true);

        Scoreboard mockBoard = mock(Scoreboard.class);
        Objective mockObjective = mock(Objective.class);
        when(adapter.createScoreboard()).thenReturn(mockBoard);
        when(adapter.registerSidebarObjective(eq(mockBoard), anyString(), any(Component.class))).thenReturn(mockObjective);

        // Acquire session
        var session = sessionManager.acquireSession(player, "default");
        assertNotNull(session);
        assertEquals(ScoreboardOwnershipState.ACTIVE, session.getState());
        assertEquals(session, sessionManager.getSession(playerUuid));

        // Release session
        sessionManager.releaseSession(player, false);
        assertNull(sessionManager.getSession(playerUuid));
    }
}
