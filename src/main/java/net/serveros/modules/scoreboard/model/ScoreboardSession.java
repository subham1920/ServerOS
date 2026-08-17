package net.serveros.modules.scoreboard.model;

import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe runtime session tracking a player's scoreboard ownership, previous state,
 * active template, and rendered line cache.
 */
public class ScoreboardSession {

    public static final int MAX_LINES = 15;

    private final UUID playerUuid;
    private final long sessionId;
    private final Scoreboard previousScoreboard;
    private final Scoreboard ownedScoreboard;
    private final Objective sidebarObjective;
    private final AtomicReference<ScoreboardOwnershipState> state;

    private volatile String activeTemplateId;
    private volatile Component currentTitle;
    private final Component[] currentLines = new Component[MAX_LINES];
    private volatile int titleFrameIndex = 0;
    private volatile long lastRenderTimestamp = 0;

    public ScoreboardSession(
            UUID playerUuid,
            long sessionId,
            Scoreboard previousScoreboard,
            Scoreboard ownedScoreboard,
            Objective sidebarObjective,
            ScoreboardOwnershipState initialState,
            String initialTemplateId
    ) {
        this.playerUuid = Objects.requireNonNull(playerUuid, "playerUuid cannot be null");
        this.sessionId = sessionId;
        this.previousScoreboard = previousScoreboard;
        this.ownedScoreboard = ownedScoreboard;
        this.sidebarObjective = sidebarObjective;
        this.state = new AtomicReference<>(initialState != null ? initialState : ScoreboardOwnershipState.UNOWNED);
        this.activeTemplateId = initialTemplateId != null ? initialTemplateId : "default";
        this.currentTitle = Component.empty();
    }

    public UUID getPlayerUuid() {
        return playerUuid;
    }

    public long getSessionId() {
        return sessionId;
    }

    public Scoreboard getPreviousScoreboard() {
        return previousScoreboard;
    }

    public Scoreboard getOwnedScoreboard() {
        return ownedScoreboard;
    }

    public Objective getSidebarObjective() {
        return sidebarObjective;
    }

    public ScoreboardOwnershipState getState() {
        return state.get();
    }

    public boolean compareAndSetState(ScoreboardOwnershipState expected, ScoreboardOwnershipState next) {
        return state.compareAndSet(expected, next);
    }

    public void setState(ScoreboardOwnershipState next) {
        state.set(next);
    }

    public String getActiveTemplateId() {
        return activeTemplateId;
    }

    public void setActiveTemplateId(String activeTemplateId) {
        this.activeTemplateId = activeTemplateId;
    }

    public Component getCurrentTitle() {
        return currentTitle;
    }

    public void setCurrentTitle(Component currentTitle) {
        this.currentTitle = currentTitle;
    }

    public Component getLine(int slot) {
        if (slot < 0 || slot >= MAX_LINES) return null;
        return currentLines[slot];
    }

    public void setLine(int slot, Component component) {
        if (slot >= 0 && slot < MAX_LINES) {
            currentLines[slot] = component;
        }
    }

    public void clearLines() {
        for (int i = 0; i < MAX_LINES; i++) {
            currentLines[i] = null;
        }
    }

    public int getTitleFrameIndex() {
        return titleFrameIndex;
    }

    public void setTitleFrameIndex(int titleFrameIndex) {
        this.titleFrameIndex = titleFrameIndex;
    }

    public long getLastRenderTimestamp() {
        return lastRenderTimestamp;
    }

    public void setLastRenderTimestamp(long lastRenderTimestamp) {
        this.lastRenderTimestamp = lastRenderTimestamp;
    }
}
