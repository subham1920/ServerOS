package net.serveros.modules.homes;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.modules.homes.command.*;
import net.serveros.modules.homes.gui.HomeCreationPrompt;
import net.serveros.modules.homes.gui.HomesGui;
import net.serveros.modules.homes.listener.HomeTeleportListener;
import net.serveros.modules.homes.service.HomeService;
import net.serveros.modules.homes.service.HomeTeleportService;

import java.util.List;

/**
 * Homes Module: GUI-first home management platform with ordered asynchronous persistence,
 * multi-block clearance safety checks, and granular permission limits.
 */
public class HomesModule extends AbstractModule {

    private HomeService homeService;
    private HomeTeleportService teleportService;
    private HomeCreationPrompt creationPrompt;
    private HomesGui homesGui;
    private HomeTeleportListener teleportListener;

    public HomesModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("homes", "Homes")
                .description("GUI-first personal home teleportation and management.")
                .version("1.0.0")
                .dependencies(List.of())
                .build());
    }

    @Override
    public void onLoad() {
        this.homeService = new HomeService(plugin);
        this.teleportService = new HomeTeleportService(plugin);
        this.creationPrompt = new HomeCreationPrompt(plugin, homeService);
        this.homesGui = new HomesGui(plugin, homeService, teleportService, creationPrompt);
        this.teleportListener = new HomeTeleportListener(teleportService, homeService);
        logger.debug("Homes module resources loaded.");
    }

    @Override
    public void onEnable() {
        // Register event listeners
        registerListener(teleportListener);
        registerListener(creationPrompt);

        // Register module commands
        plugin.getCommandService().registerCommand(new HomeCommand(plugin, homeService, teleportService, homesGui));
        plugin.getCommandService().registerCommand(new SetHomeCommand(plugin, homeService, creationPrompt));
        plugin.getCommandService().registerCommand(new DelHomeCommand(plugin, homeService, homesGui));
        plugin.getCommandService().registerCommand(new HomesCommand(plugin, homesGui));
        plugin.getCommandService().registerCommand(new HomeInfoCommand(plugin, homeService, teleportService));

        logger.info("Homes module enabled successfully.");
    }

    @Override
    public void onDisable() {
        super.onDisable();

        if (teleportService != null) {
            teleportService.shutdown();
        }
        if (homeService != null) {
            homeService.shutdown();
        }

        logger.info("Homes module disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        if (homeService != null) {
            homeService.clearCache();
        }
        logger.info("Homes configuration and cache reloaded.");
    }

    public HomeService getHomeService() {
        return homeService;
    }

    public HomeTeleportService getTeleportService() {
        return teleportService;
    }

    public HomesGui getHomesGui() {
        return homesGui;
    }
}
