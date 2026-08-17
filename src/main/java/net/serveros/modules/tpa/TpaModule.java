package net.serveros.modules.tpa;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.modules.tpa.command.*;
import net.serveros.modules.tpa.gui.TpaIncomingRequestsGui;
import net.serveros.modules.tpa.gui.TpaOutgoingRequestsGui;
import net.serveros.modules.tpa.gui.TpaPlayerSelectionGui;
import net.serveros.modules.tpa.listener.TpaTeleportListener;
import net.serveros.modules.tpa.service.TpaService;
import net.serveros.modules.tpa.service.TpaTeleportService;

import java.util.List;

/**
 * TPA Module: Concurrency-safe, GUI-first teleport request system with atomic CAS state transitions,
 * persistent toggle preferences, and centralized expiration management.
 */
public class TpaModule extends AbstractModule {

    private TpaService tpaService;
    private TpaTeleportService teleportService;
    private TpaPlayerSelectionGui playerSelectionGui;
    private TpaIncomingRequestsGui incomingRequestsGui;
    private TpaOutgoingRequestsGui outgoingRequestsGui;
    private TpaTeleportListener teleportListener;

    public TpaModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("tpa", "TPA")
                .description("GUI-first teleport request and player-to-player teleportation system.")
                .version("1.0.0")
                .dependencies(List.of())
                .build());
    }

    @Override
    public void onLoad() {
        this.tpaService = new TpaService(plugin);
        this.teleportService = new TpaTeleportService(plugin);
        this.playerSelectionGui = new TpaPlayerSelectionGui(plugin, tpaService);
        this.incomingRequestsGui = new TpaIncomingRequestsGui(plugin, tpaService);
        this.outgoingRequestsGui = new TpaOutgoingRequestsGui(plugin, tpaService);
        this.teleportListener = new TpaTeleportListener(teleportService, tpaService);

        logger.debug("TPA module resources loaded.");
    }

    @Override
    public void onEnable() {
        // Initialize services
        tpaService.init(teleportService);

        // Register event listener
        registerListener(teleportListener);

        // Register commands
        plugin.getCommandService().registerCommand(new TpaCommand(plugin, tpaService, playerSelectionGui));
        plugin.getCommandService().registerCommand(new TpaHereCommand(plugin, tpaService, playerSelectionGui));
        plugin.getCommandService().registerCommand(new TpAcceptCommand(plugin, tpaService, incomingRequestsGui));
        plugin.getCommandService().registerCommand(new TpDenyCommand(plugin, tpaService, incomingRequestsGui));
        plugin.getCommandService().registerCommand(new TpCancelCommand(plugin, tpaService, outgoingRequestsGui));
        plugin.getCommandService().registerCommand(new TpToggleCommand(plugin, tpaService));

        logger.info("TPA module enabled successfully.");
    }

    @Override
    public void onDisable() {
        super.onDisable();

        if (teleportService != null) {
            teleportService.shutdown();
        }
        if (tpaService != null) {
            tpaService.shutdown();
        }

        logger.info("TPA module disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        logger.info("TPA configuration reloaded.");
    }

    public TpaService getTpaService() {
        return tpaService;
    }

    public TpaTeleportService getTeleportService() {
        return teleportService;
    }
}
