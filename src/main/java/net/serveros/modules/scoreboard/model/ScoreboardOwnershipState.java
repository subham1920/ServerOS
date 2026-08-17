package net.serveros.modules.scoreboard.model;

/**
 * Atomic lifecycle states of a player's Scoreboard session.
 */
public enum ScoreboardOwnershipState {
    UNOWNED,
    ACQUIRING,
    ACTIVE,
    RELEASING,
    RESTORED
}
