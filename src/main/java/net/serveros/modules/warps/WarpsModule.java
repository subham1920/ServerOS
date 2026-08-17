package net.serveros.modules.warps;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.modules.warps.command.*;
import net.serveros.modules.warps.gui.WarpConfirmDeleteGui;
import net.serveros.modules.warps.gui.WarpCreationPrompt;
import net.serveros.modules.warps.gui.WarpEditGui;
import net.serveros.modules.warps.gui.WarpsGui;
import net.serveros.modules.warps.listener.WarpTeleportListener;
import net.serveros.modules.warps.service.WarpService;
import net.serveros.modules.warps.service.WarpTeleportService;

import java.util.List;

/**
 * Warps Module: Production-grade, GUI-first warp management platform featuring
 * access-controlled warps, collision safety validation, and sequential async persistence.
 */
public class WarpsModule extends AbstractModule {

    private WarpService warpService;
    private WarpTeleportService teleportService;
    private WarpCreationPrompt creationPrompt;
    private WarpEditGui editGui;
    private WarpConfirmDeleteGui confirmDeleteGui;
    private WarpsGui warpsGui;
    private WarpTeleportListener teleportListener;

    public WarpsModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("warps", "Warps")
                .description("GUI-first warp management and public/private warp teleportation system.")
                .version("1.0.0")
                .dependencies(List.of())
                .build());
    }

    @Override
    public void onLoad() {
        this.warpService = new WarpService(plugin);
        this.teleportService = new WarpTeleportService(plugin);
        this.creationPrompt = new WarpCreationPrompt(plugin, warpService, teleportService);
        this.editGui = new WarpEditGui(plugin, warpService);
        this.confirmDeleteGui = new WarpConfirmDeleteGui(plugin, warpService, teleportService);
        this.warpsGui = new WarpsGui(plugin, warpService, teleportService, editGui, creationPrompt);
        this.teleportListener = new WarpTeleportListener(teleportService);

        // Cross-wire GUI components
        this.editGui.init(confirmDeleteGui, warpsGui);
        this.confirmDeleteGui.init(warpsGui, editGui);

        logger.debug("Warps module components loaded.");
    }

    @Override
    public void onEnable() {
        // Load stored warps into memory
        warpService.init();

        // Register event listeners
        registerListener(teleportListener);
        registerListener(creationPrompt);

        // Register commands
        plugin.getCommandService().registerCommand(new WarpCommand(plugin, warpService, teleportService, warpsGui));
        plugin.getCommandService().registerCommand(new WarpsCommand(plugin, warpsGui));
        plugin.getCommandService().registerCommand(new SetWarpCommand(plugin, warpService, teleportService, creationPrompt));
        plugin.getCommandService().registerCommand(new DelWarpCommand(plugin, warpService, warpsGui, confirmDeleteGui));
        plugin.getCommandService().registerCommand(new WarpInfoCommand(plugin, warpService, teleportService));

        logger.info("Warps module enabled successfully.");
    }

    @Override
    public void onDisable() {
        super.onDisable();

        if (creationPrompt != null) {
            creationPrompt.shutdown();
        }
        if (teleportService != null) {
            teleportService.shutdown();
        }
        if (warpService != null) {
            warpService.shutdown();
        }

        logger.info("Warps module disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        logger.info("Warps module configuration reloaded.");
    }

    public WarpService getWarpService() {
        return warpService;
    }

    public WarpTeleportService getTeleportService() {
        return teleportService;
    }
}
