package net.serveros.modules.utilities.listener;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.MaintenanceService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import java.util.Objects;
import java.util.UUID;

/**
 * Event listener enforcing maintenance mode during the asynchronous pre-login handshake.
 */
public class MaintenancePreLoginListener implements Listener {

    private final ServerOSPlugin plugin;
    private final MaintenanceService maintenanceService;

    public MaintenancePreLoginListener(ServerOSPlugin plugin, MaintenanceService maintenanceService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.maintenanceService = Objects.requireNonNull(maintenanceService, "maintenanceService cannot be null");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        // If already disallowed (e.g. by Phase 4 Ban enforcement), preserve existing rejection
        if (event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED) {
            return;
        }

        if (!maintenanceService.isMaintenanceEnabled()) {
            return;
        }

        UUID playerUuid = event.getUniqueId();
        if (maintenanceService.canBypassMaintenance(playerUuid)) {
            return;
        }

        // Player is not authorized to bypass maintenance -> Disallow connection
        String reason = maintenanceService.getState().reason();
        ConfigFile config = plugin.getConfigurationService() != null ? plugin.getConfigurationService().getModuleConfig("server-utilities") : null;
        ServerUtilityConfig utilityConfig = ServerUtilityConfig.loadFrom(config);

        String kickTemplate = utilityConfig.maintenanceKickMessage();
        Component kickMessage = plugin.getMessageService().parse(kickTemplate, PlaceholderRegistry.of("reason", reason));

        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, kickMessage);
    }
}
