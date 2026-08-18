package net.serveros.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TablistService;
import net.serveros.modules.tablist.service.TablistUpdateScheduler;
import org.bukkit.Server;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReloadTaskLifecycleTest {

    private ServerOSPlugin plugin;
    private Server server;
    private BukkitScheduler bukkitScheduler;
    private TablistService tablistService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        bukkitScheduler = mock(BukkitScheduler.class);
        tablistService = mock(TablistService.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(bukkitScheduler);

        TablistConfig mockConfig = mock(TablistConfig.class);
        when(mockConfig.updateIntervalTicks()).thenReturn(20);
        when(mockConfig.animationEnabled()).thenReturn(true);
        when(mockConfig.animationIntervalTicks()).thenReturn(10);
        when(tablistService.getConfig()).thenReturn(mockConfig);
    }

    @Test
    @DisplayName("TablistUpdateScheduler cancels active tasks before rescheduling during reload")
    void testSchedulerLifecycle() {
        BukkitTask task1 = mock(BukkitTask.class);
        BukkitTask task2 = mock(BukkitTask.class);
        when(bukkitScheduler.runTaskTimer(eq(plugin), any(Runnable.class), eq(20L), eq(20L))).thenReturn(task1);
        when(bukkitScheduler.runTaskTimer(eq(plugin), any(Runnable.class), eq(10L), eq(10L))).thenReturn(task2);

        TablistUpdateScheduler scheduler = new TablistUpdateScheduler(plugin, tablistService);

        // Initial Start
        scheduler.start();
        verify(bukkitScheduler, times(1)).runTaskTimer(eq(plugin), any(Runnable.class), eq(20L), eq(20L));
        verify(bukkitScheduler, times(1)).runTaskTimer(eq(plugin), any(Runnable.class), eq(10L), eq(10L));

        // Reload: Calling start() again must cancel the previous tasks
        scheduler.start();
        verify(task1, times(1)).cancel();
        verify(task2, times(1)).cancel();

        // Stop
        scheduler.stop();
        verify(task1, times(2)).cancel();
        verify(task2, times(2)).cancel();
    }
}
