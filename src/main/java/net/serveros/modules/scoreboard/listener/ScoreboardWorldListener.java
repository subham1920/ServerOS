package net.serveros.modules.scoreboard.listener;

import net.serveros.modules.scoreboard.service.ScoreboardService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;

import java.util.Objects;

/**
 * Listener updating world-specific scoreboard templates upon world change.
 */
public class ScoreboardWorldListener implements Listener {

    private final ScoreboardService scoreboardService;

    public ScoreboardWorldListener(ScoreboardService scoreboardService) {
        this.scoreboardService = Objects.requireNonNull(scoreboardService, "scoreboardService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldChange(PlayerChangedWorldEvent event) {
        scoreboardService.onWorldChange(event.getPlayer());
    }
}
