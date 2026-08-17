package net.serveros.core.scheduler;

import net.serveros.ServerOSPlugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;

import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * Provides safe asynchronous and synchronous task scheduling across Paper and Spigot.
 */
public class SchedulerService implements Executor {

    private final ServerOSPlugin plugin;
    private final BukkitScheduler scheduler;

    public SchedulerService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.scheduler = plugin.getServer().getScheduler();
    }

    @Override
    public void execute(Runnable command) {
        runAsync(command);
    }

    /**
     * Executes a task asynchronously.
     *
     * @param runnable Task to execute
     * @return CompletableFuture completing when task finishes
     */
    public CompletableFuture<Void> runAsync(Runnable runnable) {
        CompletableFuture<Void> future = new CompletableFuture<>();
        scheduler.runTaskAsynchronously(plugin, () -> {
            try {
                runnable.run();
                future.complete(null);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        return future;
    }

    /**
     * Supplies a value asynchronously.
     *
     * @param supplier Value supplier
     * @param <T>      Return type
     * @return CompletableFuture holding the supplied value
     */
    public <T> CompletableFuture<T> supplyAsync(Supplier<T> supplier) {
        CompletableFuture<T> future = new CompletableFuture<>();
        scheduler.runTaskAsynchronously(plugin, () -> {
            try {
                T result = supplier.get();
                future.complete(result);
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        });
        return future;
    }

    /**
     * Runs a task on the primary server thread.
     *
     * @param runnable Task to execute
     */
    public void runSync(Runnable runnable) {
        if (plugin.getServer().isPrimaryThread()) {
            runnable.run();
        } else {
            scheduler.runTask(plugin, runnable);
        }
    }

    /**
     * Calls a value provider on the primary server thread and returns a future.
     *
     * @param callable Callable returning value
     * @param <T>      Return type
     * @return CompletableFuture completed with result
     */
    public <T> CompletableFuture<T> callSync(Callable<T> callable) {
        CompletableFuture<T> future = new CompletableFuture<>();
        if (plugin.getServer().isPrimaryThread()) {
            try {
                future.complete(callable.call());
            } catch (Throwable t) {
                future.completeExceptionally(t);
            }
        } else {
            scheduler.runTask(plugin, () -> {
                try {
                    future.complete(callable.call());
                } catch (Throwable t) {
                    future.completeExceptionally(t);
                }
            });
        }
        return future;
    }

    public BukkitTask runTaskLater(Runnable runnable, long delayTicks) {
        return scheduler.runTaskLater(plugin, runnable, delayTicks);
    }

    public BukkitTask runTaskLaterAsync(Runnable runnable, long delayTicks) {
        return scheduler.runTaskLaterAsynchronously(plugin, runnable, delayTicks);
    }

    public BukkitTask runTaskTimer(Runnable runnable, long delayTicks, long periodTicks) {
        return scheduler.runTaskTimer(plugin, runnable, delayTicks, periodTicks);
    }

    public BukkitTask runTaskTimerAsync(Runnable runnable, long delayTicks, long periodTicks) {
        return scheduler.runTaskTimerAsynchronously(plugin, runnable, delayTicks, periodTicks);
    }
}
