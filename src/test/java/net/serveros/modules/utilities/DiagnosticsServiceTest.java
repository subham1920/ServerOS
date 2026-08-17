package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.utilities.model.CheapDiagnosticsSnapshot;
import net.serveros.modules.utilities.model.ExpensiveDiagnosticsSnapshot;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.DiagnosticsService;
import net.serveros.modules.utilities.service.MaintenanceService;
import org.bukkit.Chunk;
import org.bukkit.Server;
import org.bukkit.World;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DiagnosticsServiceTest {

    private ServerOSPlugin plugin;
    private Server server;
    private MaintenanceService maintenanceService;
    private DiagnosticsService diagnosticsService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        maintenanceService = mock(MaintenanceService.class);

        when(plugin.getServer()).thenReturn(server);
        when(server.getTPS()).thenReturn(new double[]{20.0, 19.9, 19.8});
        when(server.getAverageTickTime()).thenReturn(15.2);
        when(server.getOnlinePlayers()).thenReturn(List.of());
        when(server.getMaxPlayers()).thenReturn(100);
        when(maintenanceService.isMaintenanceEnabled()).thenReturn(false);

        diagnosticsService = new DiagnosticsService(plugin, maintenanceService);
    }

    @Test
    @DisplayName("Should gather and cache cheap diagnostics snapshot")
    void testCheapSnapshot() {
        ServerUtilityConfig config = ServerUtilityConfig.defaults();
        CheapDiagnosticsSnapshot snapshot1 = diagnosticsService.getCheapSnapshot(config);

        assertNotNull(snapshot1);
        assertEquals(20.0, snapshot1.tps1m());
        assertEquals(15.2, snapshot1.mspt());
        assertEquals(100, snapshot1.maxPlayers());

        // Second call should return cached object within 5 seconds
        CheapDiagnosticsSnapshot snapshot2 = diagnosticsService.getCheapSnapshot(config);
        assertSame(snapshot1, snapshot2);
    }

    @Test
    @DisplayName("Should gather expensive metrics per world")
    void testExpensiveSnapshot() {
        World world = mock(World.class);
        when(world.getName()).thenReturn("world");
        when(world.getLoadedChunks()).thenReturn(new Chunk[12]);
        when(world.getEntityCount()).thenReturn(45);
        when(server.getWorlds()).thenReturn(List.of(world));

        ServerUtilityConfig config = ServerUtilityConfig.defaults();
        ExpensiveDiagnosticsSnapshot exp = diagnosticsService.getExpensiveSnapshot(config, false);

        assertNotNull(exp);
        assertEquals(12, exp.totalLoadedChunks());
        assertEquals(45, exp.totalEntities());
        assertEquals(12, exp.perWorldChunks().get("world"));
        assertEquals(45, exp.perWorldEntities().get("world"));
    }
}
