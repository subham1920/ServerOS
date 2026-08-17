package net.serveros.modules.scoreboard.adapter;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

/**
 * Interface isolating platform-specific Scoreboard and Objective capabilities.
 */
public interface ScoreboardPlatformAdapter {

    /**
     * Allocates a new, isolated Scoreboard instance.
     */
    Scoreboard createScoreboard();

    /**
     * Registers and configures a sidebar objective on the given scoreboard.
     */
    Objective registerSidebarObjective(Scoreboard scoreboard, String name, Component title);

    /**
     * Sets the formatted display title of the objective.
     */
    void setObjectiveTitle(Objective objective, Component title);

    /**
     * Sets the visible line content (customName) and score order value for a slot.
     */
    void setScoreLine(Objective objective, int lineIndex, int scoreValue, Component customName);

    /**
     * Resets/evicts a score slot from the objective.
     */
    void resetScoreLine(Objective objective, int lineIndex);

    /**
     * Sets the player's active scoreboard.
     */
    void setScoreboard(Player player, Scoreboard scoreboard);

    /**
     * Unregisters an objective cleanly.
     */
    void unregisterObjective(Objective objective);
}
