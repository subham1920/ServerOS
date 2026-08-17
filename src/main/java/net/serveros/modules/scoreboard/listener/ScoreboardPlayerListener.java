package net.serveros.modules.scoreboard.listener;

import net.serveros.modules.scoreboard.service.ScoreboardService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;

/**
 * Listener handling scoreboard session acquisition on join and release on quit.
 */
public class ScoreboardPlayerListener implements Listener {

    private final ScoreboardService scoreboardService;

    public ScoreboardPlayerListener(ScoreboardService scoreboardService) {
        this.scoreboardService = Objects.requireNonNull(scoreboardService, "scoreboardService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        scoreboardService.onPlayerJoin(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        scoreboardService.onPlayerQuit(event.getPlayer());
    }
}
