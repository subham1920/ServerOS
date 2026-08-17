package net.serveros.modules.scoreboard.service;

import net.kyori.adventure.text.Component;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.ScoreboardOwnershipState;
import net.serveros.modules.scoreboard.model.ScoreboardSession;
import net.serveros.modules.scoreboard.model.ScoreboardTakeoverPolicy;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.Collection;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Manager coordinating lifecycle transitions (acquisition, release, restoration, and external takeover)
 * for player scoreboard sessions.
 */
public class ScoreboardSessionManager {

    private final ScoreboardPlatformAdapter adapter;
    private final ConcurrentHashMap<UUID, ScoreboardSession> sessions = new ConcurrentHashMap<>();
    private final AtomicLong sessionCounter = new AtomicLong(0);

    public ScoreboardSessionManager(ScoreboardPlatformAdapter adapter) {
        this.adapter = Objects.requireNonNull(adapter, "adapter cannot be null");
    }

    /**
     * Safely acquires a dedicated Scoreboard session for a player.
     */
    public ScoreboardSession acquireSession(Player player, String initialTemplateId) {
        if (player == null || !player.isOnline()) return null;

        UUID uuid = player.getUniqueId();
        ScoreboardSession existing = sessions.get(uuid);
        if (existing != null && existing.getState() == ScoreboardOwnershipState.ACTIVE) {
            return existing;
        }

        long sessionId = sessionCounter.incrementAndGet();
        Scoreboard previousScoreboard = player.getScoreboard();

        Scoreboard ownedScoreboard = adapter.createScoreboard();
        Objective objective = adapter.registerSidebarObjective(ownedScoreboard, "serveros_sidebar", Component.empty());

        ScoreboardSession session = new ScoreboardSession(
                uuid,
                sessionId,
                previousScoreboard,
                ownedScoreboard,
                objective,
                ScoreboardOwnershipState.ACQUIRING,
                initialTemplateId
        );

        sessions.put(uuid, session);

        // Assign owned scoreboard to player
        adapter.setScoreboard(player, ownedScoreboard);
        session.setState(ScoreboardOwnershipState.ACTIVE);

        return session;
    }

    /**
     * Safely releases a player's Scoreboard session and restores their previous scoreboard.
     */
    public void releaseSession(Player player, boolean restorePrevious) {
        if (player == null) return;

        UUID uuid = player.getUniqueId();
        ScoreboardSession session = sessions.remove(uuid);
        if (session == null) return;

        if (!session.compareAndSetState(ScoreboardOwnershipState.ACTIVE, ScoreboardOwnershipState.RELEASING)) {
            return;
        }

        try {
            if (restorePrevious && player.isOnline()) {
                Scoreboard target = session.getPreviousScoreboard();
                if (target == null && Bukkit.getScoreboardManager() != null) {
                    target = Bukkit.getScoreboardManager().getMainScoreboard();
                }
                if (target != null) {
                    adapter.setScoreboard(player, target);
                }
            }

            if (session.getSidebarObjective() != null) {
                adapter.unregisterObjective(session.getSidebarObjective());
            }
        } finally {
            session.setState(ScoreboardOwnershipState.RESTORED);
        }
    }

    /**
     * Checks if an external plugin changed the player's active scoreboard and enforces takeover policy.
     */
    public void checkExternalTakeover(Player player, ScoreboardTakeoverPolicy policy) {
        if (player == null || !player.isOnline()) return;

        ScoreboardSession session = sessions.get(player.getUniqueId());
        if (session == null || session.getState() != ScoreboardOwnershipState.ACTIVE) return;

        if (player.getScoreboard() != session.getOwnedScoreboard()) {
            switch (policy) {
                case RECLAIM -> adapter.setScoreboard(player, session.getOwnedScoreboard());
                case YIELD -> releaseSession(player, false);
                case IGNORE -> {}
            }
        }
    }

    public ScoreboardSession getSession(UUID playerUuid) {
        return sessions.get(playerUuid);
    }

    public Collection<ScoreboardSession> getActiveSessions() {
        return sessions.values();
    }

    /**
     * Releases all active scoreboard sessions cleanly on server disable/reload.
     */
    public void releaseAll(boolean restorePrevious) {
        for (ScoreboardSession session : sessions.values()) {
            Player player = (Bukkit.getServer() != null) ? Bukkit.getPlayer(session.getPlayerUuid()) : null;
            if (player != null && player.isOnline()) {
                releaseSession(player, restorePrevious);
            } else {
                if (session.getSidebarObjective() != null) {
                    adapter.unregisterObjective(session.getSidebarObjective());
                }
                session.setState(ScoreboardOwnershipState.RESTORED);
            }
        }
        sessions.clear();
    }
}
