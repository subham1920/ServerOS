package net.serveros.modules.tablist.service;

import net.serveros.ServerOSPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.util.Objects;

/**
 * Scheduler managing periodic background updates for tablist TPS, ping, and multi-frame animation.
 */
public class TablistUpdateScheduler {

    private final ServerOSPlugin plugin;
    private final TablistService tablistService;

    private BukkitTask periodicTask;
    private BukkitTask animationTask;

    public TablistUpdateScheduler(ServerOSPlugin plugin, TablistService tablistService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.tablistService = Objects.requireNonNull(tablistService, "tablistService cannot be null");
    }

    /**
     * Starts all periodic tablist background tasks.
     */
    public void start() {
        stop();

        if (plugin.getServer() == null) return;

        int updateInterval = tablistService.getConfig().updateIntervalTicks();
        this.periodicTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
            try {
                // Update TPS
                if (plugin.getServer() != null) {
                    double[] tps = plugin.getServer().getTPS();
                    if (tps != null && tps.length > 0) {
                        tablistService.updateTps(tps[0]);
                    }
                }
                // Refresh headers/footers for dynamic counts and pings
                tablistService.updateAllHeaderFooter();
            } catch (Throwable ignored) {}
        }, updateInterval, updateInterval);

        if (tablistService.getConfig().animationEnabled()) {
            int animInterval = tablistService.getConfig().animationIntervalTicks();
            this.animationTask = plugin.getServer().getScheduler().runTaskTimer(plugin, () -> {
                try {
                    tablistService.tickAnimation();
                } catch (Throwable ignored) {}
            }, animInterval, animInterval);
        }
    }

    /**
     * Stops all active periodic tasks.
     */
    public void stop() {
        if (periodicTask != null) {
            periodicTask.cancel();
            periodicTask = null;
        }
        if (animationTask != null) {
            animationTask.cancel();
            animationTask = null;
        }
    }
}
