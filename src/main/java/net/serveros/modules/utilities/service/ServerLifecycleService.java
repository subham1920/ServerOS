package net.serveros.modules.utilities.service;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.utilities.model.RestartTask;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Service managing scheduled server restart and shutdown countdowns with safe fallbacks.
 */
public class ServerLifecycleService {

    private final ServerOSPlugin plugin;
    private final AtomicReference<RestartTask> activeTask = new AtomicReference<>(null);

    public ServerLifecycleService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public synchronized boolean schedule(int delaySeconds, String reason, CommandSender sender, boolean isRestart, ServerUtilityConfig config) {
        if (activeTask.get() != null) {
            return false;
        }

        int seconds = Math.max(1, delaySeconds);
        UUID initiatorUuid = (sender instanceof Player p) ? p.getUniqueId() : null;
        String initiatorName = (sender != null) ? sender.getName() : "Console";
        String cleanReason = (reason != null && !reason.isBlank()) ? reason : "Scheduled maintenance";

        String actionWord = isRestart ? "restart" : "shutdown";
        broadcastLifecycleMessage("<gold><bold>SERVER ALERT:</bold></gold> <yellow>Server " + actionWord + " scheduled in " + seconds + " seconds (" + cleanReason + ").</yellow>", config);

        BukkitTask task = plugin.getServer().getScheduler().runTaskTimer(plugin, new Runnable() {
            int remaining = seconds;

            @Override
            public void run() {
                if (remaining <= 0) {
                    cancelCurrentTask();
                    executeLifecycle(isRestart);
                    return;
                }

                if (config != null && config.countdownBroadcastIntervals().contains(remaining)) {
                    broadcastLifecycleMessage("<gold><bold>SERVER ALERT:</bold></gold> <yellow>Server " + actionWord + " in " + remaining + " second" + (remaining == 1 ? "" : "s") + "...</yellow>", config);
                }

                Component actionbar = plugin.getMessageService().parse("<red><bold>Server " + actionWord.toUpperCase() + ":</bold></red> <yellow>" + remaining + "s</yellow>");
                for (Player p : plugin.getServer().getOnlinePlayers()) {
                    p.sendActionBar(actionbar);
                }

                remaining--;
            }
        }, 20L, 20L);

        RestartTask restartTask = new RestartTask(isRestart, seconds, System.currentTimeMillis(), initiatorUuid, initiatorName, cleanReason, task);
        activeTask.set(restartTask);
        return true;
    }

    public synchronized boolean cancel(CommandSender sender, ServerUtilityConfig config) {
        RestartTask task = activeTask.getAndSet(null);
        if (task == null) {
            return false;
        }

        if (task.bukkitTask() != null) {
            task.bukkitTask().cancel();
        }

        String cancelledBy = (sender != null) ? sender.getName() : "Console";
        String actionWord = task.isRestart() ? "restart" : "shutdown";
        broadcastLifecycleMessage("<green><bold>SERVER NOTICE:</bold></green> <gray>Server " + actionWord + " has been cancelled by <yellow>" + cancelledBy + "</yellow>.</gray>", config);

        Component clearActionbar = Component.empty();
        for (Player p : plugin.getServer().getOnlinePlayers()) {
            p.sendActionBar(clearActionbar);
        }

        return true;
    }

    private void cancelCurrentTask() {
        RestartTask task = activeTask.getAndSet(null);
        if (task != null && task.bukkitTask() != null) {
            task.bukkitTask().cancel();
        }
    }

    public void executeLifecycle(boolean isRestart) {
        plugin.getLogger().info("Executing safe server " + (isRestart ? "restart" : "shutdown") + " sequence...");

        try {
            plugin.getServer().savePlayers();
            for (World world : plugin.getServer().getWorlds()) {
                world.save();
            }
        } catch (Throwable t) {
            plugin.getLogger().warning("Error saving data during lifecycle shutdown: " + t.getMessage());
        }

        if (isRestart) {
            try {
                org.bukkit.Bukkit.spigot().restart();
                return;
            } catch (Throwable ex) {
                plugin.getLogger().warning("Spigot/Paper restart API unavailable (" + ex.getMessage() + "). Falling back to server shutdown.");
            }
        }

        try {
            plugin.getServer().shutdown();
        } catch (Throwable t) {
            plugin.getLogger().severe("Failed to shutdown server cleanly: " + t.getMessage());
        }
    }

    private void broadcastLifecycleMessage(String message, ServerUtilityConfig config) {
        String prefix = (config != null) ? config.restartBroadcastPrefix() : "<dark_gray>[<gradient:#ff416c:#ff4b2b><bold>RESTART</bold></gradient>]</dark_gray> ";
        Component parsed = plugin.getMessageService().parse(prefix + message);

        plugin.getServer().getConsoleSender().sendMessage(parsed);

        Sound sound = null;
        if (config != null && config.restartSound() != null) {
            try {
                sound = Sound.valueOf(config.restartSound());
            } catch (Throwable ignored) {}
        }

        for (Player p : plugin.getServer().getOnlinePlayers()) {
            p.sendMessage(parsed);
            if (sound != null) {
                try {
                    p.playSound(p.getLocation(), sound, 1.0f, 1.0f);
                } catch (Throwable ignored) {}
            }
        }
    }

    public RestartTask getActiveTask() {
        return activeTask.get();
    }

    public boolean isRestartScheduled() {
        return activeTask.get() != null;
    }

    public void shutdown() {
        cancelCurrentTask();
    }
}
