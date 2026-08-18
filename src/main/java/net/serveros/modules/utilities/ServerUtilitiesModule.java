package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.utilities.command.*;
import net.serveros.modules.utilities.gui.*;
import net.serveros.modules.utilities.listener.MaintenancePreLoginListener;
import net.serveros.modules.utilities.listener.UtilitiesPostJoinListener;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.*;

import java.util.List;

/**
 * Server Utilities module providing environment controls, broadcasts, maintenance mode,
 * lifecycle schedulers, and diagnostics.
 */
public class ServerUtilitiesModule extends AbstractModule {

    private ServerUtilityConfig config;
    private UtilityAuthorizationService authService;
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

    public ServerUtilitiesModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("server-utilities", "Server Utilities")
                .description("Comprehensive server administration utilities, environment controls, broadcasts, maintenance, lifecycle, and diagnostics.")
                .version("1.0.0")
                .dependencies(List.of())
                .optionalDependencies(List.of("player-management", "ranks"))
                .build());
    }

    @Override
    public void onEnable() {
        // 1. Load Configuration
        ConfigFile cfgFile = getPlugin().getConfigurationService().getModuleConfig("server-utilities");
        this.config = ServerUtilityConfig.loadFrom(cfgFile);

        // 2. Instantiate Services
        this.authService = new UtilityAuthorizationService(getPlugin());
        this.timeService = new TimeService(getPlugin());
        this.weatherService = new WeatherService(getPlugin());
        this.difficultyService = new DifficultyService(getPlugin());
        this.gameRuleService = new GameRuleService(getPlugin());
        this.broadcastService = new BroadcastService(getPlugin());
        this.maintenanceService = new MaintenanceService(getPlugin(), authService);
        this.lifecycleService = new ServerLifecycleService(getPlugin());
        this.diagnosticsService = new DiagnosticsService(getPlugin(), maintenanceService);
        this.worldInfoService = new WorldInfoService(getPlugin());

        // 3. Load Persistent State
        maintenanceService.loadState();

        // 4. Instantiate GUIs
        TimeWeatherGui timeWeatherGui = new TimeWeatherGui(getPlugin(), timeService, weatherService);
        DifficultyGui difficultyGui = new DifficultyGui(getPlugin(), difficultyService);
        GamerulesGui gamerulesGui = new GamerulesGui(getPlugin(), gameRuleService);
        MaintenanceSettingsGui maintenanceGui = new MaintenanceSettingsGui(getPlugin(), maintenanceService);
        RestartConfirmGui restartGui = new RestartConfirmGui(getPlugin(), lifecycleService);
        ServerDiagnosticsGui diagnosticsGui = new ServerDiagnosticsGui(getPlugin(), diagnosticsService);
        WorldInfoGui worldInfoGui = new WorldInfoGui(getPlugin(), worldInfoService);

        this.serverUtilsGui = new ServerUtilsGui(
                getPlugin(),
                timeWeatherGui,
                difficultyGui,
                gamerulesGui,
                maintenanceGui,
                restartGui,
                diagnosticsGui,
                worldInfoGui
        );

        // 5. Register Listeners
        registerListener(new MaintenancePreLoginListener(getPlugin(), maintenanceService));
        registerListener(new UtilitiesPostJoinListener(getPlugin(), maintenanceService));

        // 6. Register Dynamic Commands
        plugin.getCommandService().registerCommand(new ServerUtilsCommand(getPlugin(), serverUtilsGui));
        plugin.getCommandService().registerCommand(new TimeCommand(getPlugin(), timeService));
        plugin.getCommandService().registerCommand(new WeatherCommand(getPlugin(), weatherService));
        plugin.getCommandService().registerCommand(new DifficultyCommand(getPlugin(), difficultyService));
        plugin.getCommandService().registerCommand(new GameRuleCommand(getPlugin(), gameRuleService, gamerulesGui));
        plugin.getCommandService().registerCommand(new BroadcastCommand(getPlugin(), broadcastService));
        plugin.getCommandService().registerCommand(new MaintenanceCommand(getPlugin(), maintenanceService, maintenanceGui));
        plugin.getCommandService().registerCommand(new RestartCommand(getPlugin(), lifecycleService, restartGui));
        plugin.getCommandService().registerCommand(new DiagnosticsCommand(getPlugin(), diagnosticsService, diagnosticsGui));
        plugin.getCommandService().registerCommand(new WorldInfoCommand(getPlugin(), worldInfoService, worldInfoGui));

        getLogger().info("Server Utilities module initialized successfully.");
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (lifecycleService != null) {
            lifecycleService.shutdown();
        }
        getLogger().info("Server Utilities module disabled.");
    }

    @Override
    public void onReload() {
        super.onReload();
        ConfigFile cfgFile = getPlugin().getConfigurationService().getModuleConfig("server-utilities");
        this.config = ServerUtilityConfig.loadFrom(cfgFile);
        getLogger().info("Server Utilities configuration reloaded.");
    }

    public ServerUtilityConfig getConfig() {
        return config;
    }

    public UtilityAuthorizationService getAuthService() {
        return authService;
    }

    public TimeService getTimeService() {
        return timeService;
    }

    public WeatherService getWeatherService() {
        return weatherService;
    }

    public DifficultyService getDifficultyService() {
        return difficultyService;
    }

    public GameRuleService getGameRuleService() {
        return gameRuleService;
    }

    public BroadcastService getBroadcastService() {
        return broadcastService;
    }

    public MaintenanceService getMaintenanceService() {
        return maintenanceService;
    }

    public ServerLifecycleService getLifecycleService() {
        return lifecycleService;
    }

    public DiagnosticsService getDiagnosticsService() {
        return diagnosticsService;
    }

    public WorldInfoService getWorldInfoService() {
        return worldInfoService;
    }

    public ServerUtilsGui getServerUtilsGui() {
        return serverUtilsGui;
    }
}
