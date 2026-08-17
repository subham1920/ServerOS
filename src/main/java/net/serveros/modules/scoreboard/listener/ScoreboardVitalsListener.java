package net.serveros.modules.scoreboard.listener;

import net.serveros.modules.scoreboard.service.ScoreboardService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;

import java.util.Objects;

/**
 * Event listener updating scoreboard lines immediately upon player health or hunger changes.
 */
public class ScoreboardVitalsListener implements Listener {

    private final ScoreboardService scoreboardService;

    public ScoreboardVitalsListener(ScoreboardService scoreboardService) {
        this.scoreboardService = Objects.requireNonNull(scoreboardService, "scoreboardService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            scoreboardService.updatePlayer(player, false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onRegainHealth(EntityRegainHealthEvent event) {
        if (event.getEntity() instanceof Player player) {
            scoreboardService.updatePlayer(player, false);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onFoodChange(FoodLevelChangeEvent event) {
        if (event.getEntity() instanceof Player player) {
            scoreboardService.updatePlayer(player, false);
        }
    }
}
