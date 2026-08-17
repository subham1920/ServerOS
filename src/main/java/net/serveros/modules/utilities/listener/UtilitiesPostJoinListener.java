package net.serveros.modules.utilities.listener;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.utilities.service.MaintenanceService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.Objects;

/**
 * Event listener handling non-blocking post-join notifications.
 */
public class UtilitiesPostJoinListener implements Listener {

    private final ServerOSPlugin plugin;
    private final MaintenanceService maintenanceService;

    public UtilitiesPostJoinListener(ServerOSPlugin plugin, MaintenanceService maintenanceService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.maintenanceService = Objects.requireNonNull(maintenanceService, "maintenanceService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        if (maintenanceService.isMaintenanceEnabled()) {
            String reason = maintenanceService.getState().reason();
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (player.isOnline()) {
                    player.sendMessage(plugin.getMessageService().parse(
                            "<dark_gray>[<yellow>!</yellow>]</dark_gray> <gray>Server maintenance mode is currently <red><bold>ACTIVE</bold></red> (<white><reason></white>).</gray>",
                            PlaceholderRegistry.of("reason", reason)
                    ));
                }
            }, 20L);
        }
    }
}
