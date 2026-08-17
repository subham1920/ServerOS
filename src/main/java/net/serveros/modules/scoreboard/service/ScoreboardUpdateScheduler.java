package net.serveros.modules.scoreboard.service;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import org.bukkit.scheduler.BukkitTask;

import java.util.Objects;

/**
 * Scheduler coordinating decoupled background ticker tasks for Scoreboard vitals,
 * dynamic metrics, network ping, Vault balances, and title animations.
 */
public class ScoreboardUpdateScheduler {

    private final ServerOSPlugin plugin;
    private final ScoreboardService scoreboardService;

    private BukkitTask dynamicTask;
    private BukkitTask pingAndCountsTask;
    private BukkitTask balanceTask;
    private BukkitTask animationTask;

    public ScoreboardUpdateScheduler(ServerOSPlugin plugin, ScoreboardService scoreboardService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.scoreboardService = Objects.requireNonNull(scoreboardService, "scoreboardService cannot be null");
    }

    /**
     * Starts all decoupled periodic background tasks.
     */
    public void start() {
        stop();

        if (plugin.getServer() == null) return;
        ScoreboardConfig cfg = scoreboardService.getConfig();
        if (!cfg.enabled()) return;

        // 1. Dynamic Vitals & TPS Task (1s)
        int dynamicTicks = cfg.dynamicUpdateIntervalTicks();
        this.dynamicTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            try {
                scoreboardService.tickDynamic();
            } catch (Throwable ignored) {}
        }, dynamicTicks, dynamicTicks);

        // 2. Ping & Online Counts Task (5s)
        int pingTicks = cfg.pingUpdateIntervalTicks();
        this.pingAndCountsTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            try {
                scoreboardService.tickPingAndCounts();
            } catch (Throwable ignored) {}
        }, pingTicks, pingTicks);

        // 3. Vault Balance Task (10s)
        int balanceTicks = cfg.balanceUpdateIntervalTicks();
        this.balanceTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            try {
                scoreboardService.tickBalances();
            } catch (Throwable ignored) {}
        }, balanceTicks, balanceTicks);

        // 4. Animation Task (0.5s)
        int animTicks = cfg.animationIntervalTicks();
        this.animationTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            try {
                scoreboardService.tickAnimation();
            } catch (Throwable ignored) {}
        }, animTicks, animTicks);
    }

    /**
     * Stops all active tasks.
     */
    public void stop() {
        if (dynamicTask != null) {
            dynamicTask.cancel();
            dynamicTask = null;
        }
        if (pingAndCountsTask != null) {
            pingAndCountsTask.cancel();
            pingAndCountsTask = null;
        }
        if (balanceTask != null) {
            balanceTask.cancel();
            balanceTask = null;
        }
        if (animationTask != null) {
            animationTask.cancel();
            animationTask = null;
        }
    }
}
