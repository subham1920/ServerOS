package net.serveros;

import net.serveros.api.ServerOSAPI;
import net.serveros.core.command.CommandService;
import net.serveros.core.command.ServerOSMasterCommand;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.cooldown.CooldownService;
import net.serveros.core.gui.GuiService;
import net.serveros.core.integration.IntegrationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.MessageService;
import net.serveros.core.metrics.MetricsService;
import net.serveros.core.module.ModuleManager;
import net.serveros.core.permission.PermissionService;
import net.serveros.core.scheduler.SchedulerService;
import net.serveros.core.storage.StorageService;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main plugin class and entrypoint for ServerOS.
 */
public class ServerOSPlugin extends JavaPlugin implements ServerOSAPI {

    private static ServerOSPlugin instance;
    private final boolean isPaper;

    private ServerOSLogger logger;
    private ConfigurationService configurationService;
    private MessageService messageService;
    private StorageService storageService;
    private PermissionService permissionService;
    private IntegrationService integrationService;
    private SchedulerService schedulerService;
    private CooldownService cooldownService;
    private LocationService locationService;
    private GuiService guiService;
    private CommandService commandService;
    private ModuleManager moduleManager;
    private MetricsService metricsService;
    private net.serveros.core.authority.AuthorityResolver authorityResolver;

    public ServerOSPlugin() {
        this.isPaper = checkPaper();
    }

    public static ServerOSPlugin getInstance() {
        return instance;
    }

    private static boolean checkPaper() {
        try {
            Class.forName("io.papermc.paper.configuration.Configuration");
            return true;
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("com.destroystokyo.paper.PaperConfig");
                return true;
            } catch (ClassNotFoundException ex) {
                return false;
            }
        }
    }

    @Override
    public void onLoad() {
        instance = this;
        this.logger = new ServerOSLogger("Core");
        this.configurationService = new ConfigurationService(this);
        this.moduleManager = new ModuleManager(this);

        configurationService.init();

        // Register available modules
        moduleManager.registerModule(new net.serveros.modules.homes.HomesModule(this));
        moduleManager.registerModule(new net.serveros.modules.tpa.TpaModule(this));
        moduleManager.registerModule(new net.serveros.modules.warps.WarpsModule(this));
        moduleManager.registerModule(new net.serveros.modules.players.PlayerManagementModule(this));
        moduleManager.registerModule(new net.serveros.modules.inventory.InventoryModule(this));
        moduleManager.registerModule(new net.serveros.modules.staff.StaffModule(this));
        moduleManager.registerModule(new net.serveros.modules.ranks.RanksModule(this));
        moduleManager.registerModule(new net.serveros.modules.tablist.TablistModule(this));
        moduleManager.registerModule(new net.serveros.modules.scoreboard.ScoreboardModule(this));
        moduleManager.registerModule(new net.serveros.modules.chat.ChatModule(this));
        moduleManager.registerModule(new net.serveros.modules.spawn.SpawnModule(this));
        moduleManager.registerModule(new net.serveros.modules.playergui.PlayerGuiModule(this));
        moduleManager.registerModule(new net.serveros.modules.utilities.ServerUtilitiesModule(this));

        logger.info("Initializing ServerOS v" + getPluginMeta().getVersion() + " on " + (isPaper ? "Paper" : "Spigot") + "...");
    }

    @Override
    public void onEnable() {
        long start = System.currentTimeMillis();

        // 1. Initialize Messaging & Placeholders
        this.messageService = new MessageService(this);
        messageService.init();

        // 2. Initialize Schedulers, Cooldowns, Location
        this.schedulerService = new SchedulerService(this);
        this.cooldownService = new CooldownService();
        this.locationService = new LocationService(this);

        // 3. Initialize Storage Provider
        this.storageService = new StorageService(this);
        storageService.init();

        // 4. Initialize Permissions & Integrations
        this.permissionService = new PermissionService(this);
        permissionService.init();

        this.integrationService = new IntegrationService(this);
        integrationService.init();

        this.authorityResolver = new net.serveros.core.authority.DefaultAuthorityResolver(this);

        // 5. Initialize GUI Service
        this.guiService = new GuiService(this);
        guiService.init();

        // 6. Initialize Command Framework & Master Command
        this.commandService = new CommandService(this);
        commandService.registerCommand(new ServerOSMasterCommand(this));

        // 7. Load & Enable Modules
        moduleManager.loadModules();
        moduleManager.enableModules();

        // 8. Initialize Metrics
        this.metricsService = new MetricsService(this);
        metricsService.init();

        long duration = System.currentTimeMillis() - start;
        logger.info("ServerOS enabled successfully in " + duration + "ms! (Target: 26.2 / Java 25)");
    }

    @Override
    public void onDisable() {
        logger.info("Disabling ServerOS...");

        // 1. Disable all active modules
        if (moduleManager != null) {
            moduleManager.disableModules();
        }

        // 2. Close active GUIs
        if (guiService != null) {
            guiService.closeAll();
        }

        // 3. Unregister dynamic commands
        if (commandService != null) {
            commandService.unregisterAll();
        }

        // 4. Shutdown external integrations
        if (integrationService != null) {
            integrationService.shutdown();
        }

        // 5. Cleanly close storage provider
        if (storageService != null) {
            storageService.shutdown();
        }

        // 6. Shutdown metrics
        if (metricsService != null) {
            metricsService.shutdown();
        }

        logger.info("ServerOS disabled cleanly.");
        instance = null;
    }

    /**
     * Reloads all configuration files and active modules.
     *
     * @return Elapsed reload time in milliseconds
     */
    public long reload() {
        long start = System.currentTimeMillis();

        configurationService.reloadAll();
        messageService.refreshGlobalPlaceholders();
        moduleManager.reloadModules();

        long elapsed = System.currentTimeMillis() - start;
        logger.info("ServerOS reloaded in " + elapsed + "ms.");
        return elapsed;
    }

    public boolean isPaper() {
        return isPaper;
    }

    @Override
    public ServerOSPlugin getPlugin() {
        return this;
    }

    @Override
    public ModuleManager getModuleManager() {
        return moduleManager;
    }

    @Override
    public ConfigurationService getConfigurationService() {
        return configurationService;
    }

    @Override
    public MessageService getMessageService() {
        return messageService;
    }

    @Override
    public StorageService getStorageService() {
        return storageService;
    }

    @Override
    public PermissionService getPermissionService() {
        return permissionService;
    }

    @Override
    public CommandService getCommandService() {
        return commandService;
    }

    @Override
    public GuiService getGuiService() {
        return guiService;
    }

    @Override
    public IntegrationService getIntegrationService() {
        return integrationService;
    }

    @Override
    public SchedulerService getSchedulerService() {
        return schedulerService;
    }

    @Override
    public CooldownService getCooldownService() {
        return cooldownService;
    }

    @Override
    public LocationService getLocationService() {
        return locationService;
    }

    @Override
    public net.serveros.core.authority.AuthorityResolver getAuthorityResolver() {
        return authorityResolver;
    }
}
