package net.serveros.modules.playergui;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.modules.playergui.command.MenuCommand;
import net.serveros.modules.playergui.gui.*;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.playergui.service.PlayerHubSectionRegistry;
import net.serveros.modules.playergui.service.PlayerPreferencesFacadeService;

import java.util.List;

/**
 * ServerOS Player GUI Module (Phase 12).
 * <p>
 * Provides a unified, GUI-first hub (/menu) for ordinary players to navigate and access
 * all authorized ServerOS features (Homes, Warps, Spawn, TPA, Profile, Rank info, Preferences).
 * <p>
 * CRITICAL ARCHITECTURAL RULE:
 * This module is purely an orchestration and presentation layer. It does NOT duplicate
 * existing services, storage databases, or administrative controls.
 */
public class PlayerGuiModule extends AbstractModule {

    private PlayerHubIntegrationService integrationService;
    private PlayerHubSectionRegistry sectionRegistry;
    private PlayerPreferencesFacadeService preferencesFacade;

    private PlayerInfoGui playerInfoGui;
    private PlayerRankInfoGui rankInfoGui;
    private PlayerPreferencesGui preferencesGui;
    private ServerInfoGui serverInfoGui;
    private TpaHubGui tpaHubGui;
    private PlayerHubGui playerHubGui;

    public PlayerGuiModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("player-gui", "Player GUI")
                .description("Unified player navigation hub and GUI-first feature access platform.")
                .version("1.0.0")
                .dependencies(List.of())
                .optionalDependencies(List.of("homes", "tpa", "warps", "spawn", "chat", "ranks", "scoreboard", "player-management"))
                .build());
    }

    @Override
    public void onLoad() {
        this.integrationService = new PlayerHubIntegrationService(plugin);
        this.sectionRegistry = new PlayerHubSectionRegistry();
        this.preferencesFacade = new PlayerPreferencesFacadeService(plugin);

        this.playerInfoGui = new PlayerInfoGui(plugin, integrationService);
        this.rankInfoGui = new PlayerRankInfoGui(plugin, integrationService);
        this.preferencesGui = new PlayerPreferencesGui(plugin, preferencesFacade);
        this.serverInfoGui = new ServerInfoGui(plugin);
        this.tpaHubGui = new TpaHubGui(plugin, integrationService);

        this.playerHubGui = new PlayerHubGui(
                plugin,
                integrationService,
                sectionRegistry,
                playerInfoGui,
                rankInfoGui,
                preferencesGui,
                serverInfoGui,
                tpaHubGui
        );

        logger.debug("Player GUI module components loaded.");
    }

    @Override
    public void onEnable() {
        // Register primary command
        plugin.getCommandService().registerCommand(new MenuCommand(plugin, playerHubGui, integrationService, sectionRegistry));

        logger.info("Player GUI module enabled successfully.");
    }

    @Override
    public void onDisable() {
        super.onDisable();
        if (sectionRegistry != null) {
            sectionRegistry.clear();
        }
        logger.info("Player GUI module disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        logger.info("Player GUI configuration reloaded.");
    }

    public PlayerHubIntegrationService getIntegrationService() {
        return integrationService;
    }

    public PlayerHubSectionRegistry getSectionRegistry() {
        return sectionRegistry;
    }

    public PlayerPreferencesFacadeService getPreferencesFacade() {
        return preferencesFacade;
    }

    public PlayerHubGui getPlayerHubGui() {
        return playerHubGui;
    }

    public PlayerInfoGui getPlayerInfoGui() {
        return playerInfoGui;
    }

    public PlayerRankInfoGui getRankInfoGui() {
        return rankInfoGui;
    }

    public PlayerPreferencesGui getPreferencesGui() {
        return preferencesGui;
    }

    public ServerInfoGui getServerInfoGui() {
        return serverInfoGui;
    }

    public TpaHubGui getTpaHubGui() {
        return tpaHubGui;
    }
}
