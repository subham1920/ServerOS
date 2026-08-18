package net.serveros.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ServerOSModule;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.chat.ChatModule;
import net.serveros.modules.homes.HomesModule;
import net.serveros.modules.inventory.InventoryModule;
import net.serveros.modules.playergui.PlayerGuiModule;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.scoreboard.ScoreboardModule;
import net.serveros.modules.spawn.SpawnModule;
import net.serveros.modules.staff.StaffModule;
import net.serveros.modules.tablist.TablistModule;
import net.serveros.modules.tpa.TpaModule;
import net.serveros.modules.utilities.ServerUtilitiesModule;
import net.serveros.modules.warps.WarpsModule;
import org.bukkit.Server;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ActualModuleCountConsistencyTest {

    private ServerOSPlugin plugin;
    private ModuleManager moduleManager;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        Server server = mock(Server.class);
        ConfigurationService configService = mock(ConfigurationService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getConfigurationService()).thenReturn(configService);

        moduleManager = new ModuleManager(plugin);

        // Register all 13 feature modules
        moduleManager.registerModule(new HomesModule(plugin));
        moduleManager.registerModule(new TpaModule(plugin));
        moduleManager.registerModule(new WarpsModule(plugin));
        moduleManager.registerModule(new PlayerManagementModule(plugin));
        moduleManager.registerModule(new InventoryModule(plugin));
        moduleManager.registerModule(new StaffModule(plugin));
        moduleManager.registerModule(new RanksModule(plugin));
        moduleManager.registerModule(new TablistModule(plugin));
        moduleManager.registerModule(new ScoreboardModule(plugin));
        moduleManager.registerModule(new ChatModule(plugin));
        moduleManager.registerModule(new SpawnModule(plugin));
        moduleManager.registerModule(new PlayerGuiModule(plugin));
        moduleManager.registerModule(new ServerUtilitiesModule(plugin));
    }

    @Test
    @DisplayName("Verify exactly 13 feature modules are registered with canonical IDs")
    void testExactFeatureModuleCount() {
        assertEquals(13, moduleManager.getModules().size(), "ServerOS must have exactly 13 registered feature modules.");

        Set<String> expectedIds = Set.of(
                "homes", "tpa", "warps", "player-management", "inventory",
                "staff", "ranks", "tablist", "scoreboard", "chat",
                "spawn", "player-gui", "server-utilities"
        );

        Set<String> actualIds = moduleManager.getModules().stream()
                .map(ServerOSModule::getId)
                .collect(Collectors.toSet());

        assertEquals(expectedIds, actualIds);
    }

    @Test
    @DisplayName("Verify topological sort resolves all 13 modules without cycles")
    void testTopologicalResolution() {
        assertDoesNotThrow(() -> moduleManager.loadModules());
        assertEquals(13, moduleManager.getSortedModules().size());
    }
}
