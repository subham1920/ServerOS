package net.serveros.modules.scoreboard.adapter;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

/**
 * Paper 26.2 native adapter utilizing Adventure Components, Score customNames,
 * and NumberFormat.blank() score formatting.
 */
public class PaperScoreboardAdapter implements ScoreboardPlatformAdapter {

    private static final String LINE_ENTRY_PREFIX = "so_line_";

    @Override
    public Scoreboard createScoreboard() {
        if (Bukkit.getScoreboardManager() == null) {
            throw new IllegalStateException("Bukkit ScoreboardManager is not available");
        }
        return Bukkit.getScoreboardManager().getNewScoreboard();
    }

    @Override
    public Objective registerSidebarObjective(Scoreboard scoreboard, String name, Component title) {
        if (scoreboard == null) return null;
        Objective obj = scoreboard.registerNewObjective(
                name != null ? name : "serveros_sidebar",
                Criteria.DUMMY,
                title != null ? title : Component.empty()
        );
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        try {
            obj.numberFormat(NumberFormat.blank());
        } catch (Throwable ignored) {
            // Fallback on platforms where NumberFormat is not present
        }
        return obj;
    }

    @Override
    public void setObjectiveTitle(Objective objective, Component title) {
        if (objective == null) return;
        objective.displayName(title != null ? title : Component.empty());
    }

    @Override
    public void setScoreLine(Objective objective, int lineIndex, int scoreValue, Component customName) {
        if (objective == null) return;
        String entryKey = LINE_ENTRY_PREFIX + lineIndex;
        Score score = objective.getScore(entryKey);
        score.setScore(scoreValue);
        score.customName(customName != null ? customName : Component.empty());
        try {
            score.numberFormat(NumberFormat.blank());
        } catch (Throwable ignored) {}
    }

    @Override
    public void resetScoreLine(Objective objective, int lineIndex) {
        if (objective == null) return;
        String entryKey = LINE_ENTRY_PREFIX + lineIndex;
        Score score = objective.getScore(entryKey);
        score.resetScore();
    }

    @Override
    public void setScoreboard(Player player, Scoreboard scoreboard) {
        if (player == null || !player.isOnline() || scoreboard == null) return;
        player.setScoreboard(scoreboard);
    }

    @Override
    public void unregisterObjective(Objective objective) {
        if (objective == null) return;
        try {
            objective.unregister();
        } catch (IllegalStateException ignored) {
            // Objective already unregistered
        }
    }
}
