package net.serveros.modules.utilities;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.core.message.MessageService;
import net.serveros.modules.utilities.gui.*;
import net.serveros.modules.utilities.service.*;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UtilityGuiSecurityTest {

    private ServerOSPlugin plugin;
    private Server server;
    private World world;
    private Player player;
    private MessageService messageService;
    private ConfigurationService configService;
    private ConfigFile config;

    private TimeService timeService;
    private WeatherService weatherService;
    private DifficultyService difficultyService;
    private GameRuleService gameRuleService;
    private BroadcastService broadcastService;
    private MaintenanceService maintenanceService;
    private ServerLifecycleService lifecycleService;
    private DiagnosticsService diagnosticsService;
    private WorldInfoService worldInfoService;

    private ServerUtilsGui serverUtilsGui;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        world = mock(World.class);
        player = mock(Player.class);
        messageService = mock(MessageService.class);
        configService = mock(ConfigurationService.class);
        config = mock(ConfigFile.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getMessageService()).thenReturn(messageService);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(configService.getModuleConfig("server-utilities")).thenReturn(config);
        when(config.getString(anyString(), anyString())).thenAnswer(inv -> inv.getArgument(1));
        when(config.getInt(anyString(), anyInt())).thenAnswer(inv -> inv.getArgument(1));
        when(config.getBoolean(anyString(), anyBoolean())).thenAnswer(inv -> inv.getArgument(1));

        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");
        when(world.getUID()).thenReturn(UUID.randomUUID());
        when(world.getEnvironment()).thenReturn(World.Environment.NORMAL);
        when(world.getDifficulty()).thenReturn(org.bukkit.Difficulty.NORMAL);
        when(world.getTime()).thenReturn(6000L);
        when(world.getSpawnLocation()).thenReturn(new org.bukkit.Location(world, 0, 64, 0));
        when(world.getWorldBorder()).thenReturn(mock(org.bukkit.WorldBorder.class));
        when(server.getWorlds()).thenReturn(List.of(world));
        when(server.isPrimaryThread()).thenReturn(true);
        when(server.getOnlinePlayers()).thenReturn(List.of());
        when(player.hasPermission(anyString())).thenReturn(true);
        when(messageService.parse(anyString())).thenReturn(Component.empty());

        UtilityAuthorizationService authService = new UtilityAuthorizationService(plugin);
        timeService = new TimeService(plugin);
        weatherService = new WeatherService(plugin);
        difficultyService = new DifficultyService(plugin);
        gameRuleService = new GameRuleService(plugin);
        broadcastService = new BroadcastService(plugin);
        maintenanceService = new MaintenanceService(plugin, authService);
        lifecycleService = new ServerLifecycleService(plugin);
        diagnosticsService = new DiagnosticsService(plugin, maintenanceService);
        worldInfoService = new WorldInfoService(plugin);

        TimeWeatherGui timeWeatherGui = new TimeWeatherGui(plugin, timeService, weatherService);
        DifficultyGui difficultyGui = new DifficultyGui(plugin, difficultyService);
        GamerulesGui gamerulesGui = new GamerulesGui(plugin, gameRuleService);
        MaintenanceSettingsGui maintenanceGui = new MaintenanceSettingsGui(plugin, maintenanceService);
        RestartConfirmGui restartGui = new RestartConfirmGui(plugin, lifecycleService);
        ServerDiagnosticsGui diagnosticsGui = new ServerDiagnosticsGui(plugin, diagnosticsService);
        WorldInfoGui worldInfoGui = new WorldInfoGui(plugin, worldInfoService);

        serverUtilsGui = new ServerUtilsGui(
                plugin,
                timeWeatherGui,
                difficultyGui,
                gamerulesGui,
                maintenanceGui,
                restartGui,
                diagnosticsGui,
                worldInfoGui
        );
    }

    @Test
    @DisplayName("Should initialize and wire all 7 child GUIs cleanly")
    void testGuiWiring() {
        assertNotNull(serverUtilsGui.getTimeWeatherGui());
        assertNotNull(serverUtilsGui.getDifficultyGui());
        assertNotNull(serverUtilsGui.getGamerulesGui());
        assertNotNull(serverUtilsGui.getMaintenanceGui());
        assertNotNull(serverUtilsGui.getRestartGui());
        assertNotNull(serverUtilsGui.getDiagnosticsGui());
        assertNotNull(serverUtilsGui.getWorldInfoGui());
    }
}
