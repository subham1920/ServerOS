package net.serveros.modules.spawn;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.spawn.command.*;
import net.serveros.modules.spawn.gui.SpawnConfirmResetGui;
import net.serveros.modules.spawn.gui.SpawnInfoGui;
import net.serveros.modules.spawn.gui.SpawnSettingsGui;
import net.serveros.modules.spawn.listener.*;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnProtectionService;
import net.serveros.modules.spawn.service.SpawnService;
import net.serveros.modules.spawn.service.SpawnTeleportService;

import java.util.List;

/**
 * Spawn Module: Production-grade, GUI-first spawn management platform featuring
 * world spawn routing, global/first-join/rank spawns, safe teleport warmups,
 * Paper 26.2 async spawn setting, and void-fall rescue mechanics.
 */
public class SpawnModule extends AbstractModule {

    private SpawnAuthorizationService authorizationService;
    private SpawnService spawnService;
    private SpawnTeleportService teleportService;
    private SpawnProtectionService protectionService;

    private SpawnSettingsGui settingsGui;
    private SpawnInfoGui infoGui;
    private SpawnConfirmResetGui confirmResetGui;

    private SpawnSpawnLocationListener spawnLocationListener;
    private SpawnRespawnListener respawnListener;
    private SpawnTeleportListener teleportListener;
    private SpawnVoidListener voidListener;
    private SpawnProtectionListener protectionListener;

    public SpawnModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("spawn", "Spawn")
                .description("GUI-first server spawn management system.")
                .version("1.0.0")
                .dependencies(List.of())
                .build());
    }

    @Override
    public void onLoad() {
        StaffAuthorityService staffAuth = null;
        if (plugin.getModuleManager() != null) {
            var optPlayerMod = plugin.getModuleManager().getModule("player-management");
            if (optPlayerMod.isPresent() && optPlayerMod.get() instanceof PlayerManagementModule playerMod) {
                staffAuth = playerMod.getAuthorityService();
            }
        }
        if (staffAuth == null) {
            staffAuth = new StaffAuthorityService(plugin);
        }

        this.authorizationService = new SpawnAuthorizationService(plugin, staffAuth);
        this.spawnService = new SpawnService(plugin, authorizationService);
        this.teleportService = new SpawnTeleportService(plugin, authorizationService);
        this.protectionService = new SpawnProtectionService(plugin, spawnService, authorizationService);

        this.confirmResetGui = new SpawnConfirmResetGui(plugin, spawnService);
        this.settingsGui = new SpawnSettingsGui(plugin, spawnService, teleportService, protectionService, authorizationService);
        this.infoGui = new SpawnInfoGui(plugin, spawnService, teleportService);

        this.settingsGui.init(confirmResetGui);

        this.spawnLocationListener = new SpawnSpawnLocationListener(plugin, spawnService);
        this.respawnListener = new SpawnRespawnListener(plugin, spawnService);
        this.teleportListener = new SpawnTeleportListener(teleportService, protectionService);
        this.voidListener = new SpawnVoidListener(protectionService);
        this.protectionListener = new SpawnProtectionListener(plugin, protectionService, authorizationService);

        logger.debug("Spawn module components loaded.");
    }

    @Override
    public void onEnable() {
        // Initialize async storage cache
        spawnService.init();

        // Register listeners
        registerListener(spawnLocationListener);
        registerListener(respawnListener);
        registerListener(teleportListener);
        registerListener(voidListener);
        registerListener(protectionListener);

        // Register dynamic commands
        plugin.getCommandService().registerCommand(new SpawnCommand(plugin, spawnService, teleportService, authorizationService, settingsGui, infoGui));
        plugin.getCommandService().registerCommand(new SetSpawnCommand(plugin, spawnService, authorizationService));
        plugin.getCommandService().registerCommand(new DelSpawnCommand(plugin, spawnService, authorizationService));
        plugin.getCommandService().registerCommand(new FirstSpawnCommand(plugin, spawnService, teleportService));
        plugin.getCommandService().registerCommand(new SetFirstSpawnCommand(plugin, spawnService, authorizationService));

        logger.info("Spawn module enabled successfully.");
    }

    @Override
    public void onDisable() {
        super.onDisable();

        if (teleportService != null) {
            teleportService.shutdown();
        }
        if (protectionService != null) {
            protectionService.shutdown();
        }
        if (spawnService != null) {
            spawnService.shutdown();
        }

        logger.info("Spawn module disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        if (spawnService != null) {
            spawnService.invalidateCache();
        }
        logger.info("Spawn module configuration reloaded.");
    }

    public SpawnAuthorizationService getAuthorizationService() {
        return authorizationService;
    }

    public SpawnService getSpawnService() {
        return spawnService;
    }

    public SpawnTeleportService getTeleportService() {
        return teleportService;
    }

    public SpawnProtectionService getProtectionService() {
        return protectionService;
    }

    public SpawnSettingsGui getSettingsGui() {
        return settingsGui;
    }

    public SpawnInfoGui getInfoGui() {
        return infoGui;
    }
}
