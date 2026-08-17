package net.serveros.modules.inventory.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.inventory.service.InventorySyncService;
import org.bukkit.Server;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.when;

class OnlineInventorySyncTest {

    private ServerOSPlugin plugin;
    private InventorySyncService syncService;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        BukkitScheduler scheduler = Mockito.mock(BukkitScheduler.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);

        doAnswer(inv -> {
            Runnable task = inv.getArgument(1);
            task.run();
            return null;
        }).when(scheduler).runTask(any(ServerOSPlugin.class), any(Runnable.class));

        syncService = new InventorySyncService(plugin);
    }

    @Test
    @DisplayName("Should notify registered viewers when target inventory changes")
    void shouldNotifyRegisteredViewers() {
        UUID targetUuid = UUID.randomUUID();
        AtomicBoolean refreshed = new AtomicBoolean(false);

        syncService.registerViewer(targetUuid, () -> refreshed.set(true));
        assertTrue(syncService.hasActiveViewers(targetUuid));

        syncService.notifyTargetInventoryChanged(targetUuid);
        assertTrue(refreshed.get());

        // Unregister viewer
        refreshed.set(false);
        syncService.unregisterViewer(targetUuid, () -> {});
        syncService.shutdown();
        assertFalse(syncService.hasActiveViewers(targetUuid));
    }
}
