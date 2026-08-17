package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.ServerLifecycleService;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.scheduler.BukkitScheduler;
import org.bukkit.scheduler.BukkitTask;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ServerLifecycleServiceTest {

    private ServerOSPlugin plugin;
    private Server server;
    private BukkitScheduler scheduler;
    private MessageService messageService;
    private ServerLifecycleService lifecycleService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        scheduler = mock(BukkitScheduler.class);
        messageService = mock(MessageService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getMessageService()).thenReturn(messageService);
        when(server.getScheduler()).thenReturn(scheduler);
        when(server.getConsoleSender()).thenReturn(mock(ConsoleCommandSender.class));
        when(server.getOnlinePlayers()).thenReturn(List.of());
        when(messageService.parse(anyString())).thenReturn(net.kyori.adventure.text.Component.empty());

        lifecycleService = new ServerLifecycleService(plugin);
    }

    @Test
    @DisplayName("Should schedule a restart task")
    void testScheduleRestart() {
        BukkitTask task = mock(BukkitTask.class);
        when(scheduler.runTaskTimer(eq(plugin), any(Runnable.class), eq(20L), eq(20L))).thenReturn(task);

        ServerUtilityConfig config = ServerUtilityConfig.defaults();
        boolean scheduled = lifecycleService.schedule(30, "Maintenance", mock(ConsoleCommandSender.class), true, config);

        assertTrue(scheduled);
        assertTrue(lifecycleService.isRestartScheduled());
        assertNotNull(lifecycleService.getActiveTask());
        assertEquals(30, lifecycleService.getActiveTask().initialSeconds());
    }

    @Test
    @DisplayName("Should cancel an active restart task")
    void testCancelRestart() {
        BukkitTask task = mock(BukkitTask.class);
        when(scheduler.runTaskTimer(eq(plugin), any(Runnable.class), eq(20L), eq(20L))).thenReturn(task);

        ServerUtilityConfig config = ServerUtilityConfig.defaults();
        lifecycleService.schedule(30, "Maintenance", mock(ConsoleCommandSender.class), true, config);

        boolean cancelled = lifecycleService.cancel(mock(ConsoleCommandSender.class), config);
        assertTrue(cancelled);
        assertFalse(lifecycleService.isRestartScheduled());
        verify(task).cancel();
    }
}
