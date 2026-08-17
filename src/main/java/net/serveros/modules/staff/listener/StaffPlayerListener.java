package net.serveros.modules.staff.listener;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.staff.service.SpectateService;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.StaffNotificationService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerRespawnEvent;

/**
 * Listener managing player connection lifecycle, crash recovery, visibility synchronization,
 * and death protection during Staff Mode.
 */
public class StaffPlayerListener implements Listener {

    private final ServerOSPlugin plugin;
    private final StaffModeService staffModeService;
    private final VanishService vanishService;
    private final SpectateService spectateService;
    private final StaffNotificationService notificationService;

    public StaffPlayerListener(
            ServerOSPlugin plugin,
            StaffModeService staffModeService,
            VanishService vanishService,
            SpectateService spectateService,
            StaffNotificationService notificationService
    ) {
        this.plugin = plugin;
        this.staffModeService = staffModeService;
        this.vanishService = vanishService;
        this.spectateService = spectateService;
        this.notificationService = notificationService;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // 1. Crash/Disconnect recovery
        staffModeService.handlePlayerJoinRecovery(player);

        // 2. Vanish sync
        vanishService.updateViewerVisibility(player);
        if (vanishService.isVanished(player)) {
            vanishService.applyVisibility(player);
            event.joinMessage(null);
        }

        // 3. Staff notifications
        notificationService.notifyJoin(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        // 1. Spectate target cleanup
        spectateService.handleTargetDisconnect(player);
        if (spectateService.isSpectating(player.getUniqueId())) {
            spectateService.stopSpectating(player);
        }

        // 2. Suppress quit message if vanished
        if (vanishService.isVanished(player)) {
            event.quitMessage(null);
        }

        // 3. Staff notifications
        notificationService.notifyQuit(player);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (vanishService.isVanished(player)) {
            vanishService.applyVisibility(player);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerChangedWorld(PlayerChangedWorldEvent event) {
        Player player = event.getPlayer();
        if (vanishService.isVanished(player)) {
            vanishService.applyVisibility(player);
        }
    }

    @EventHandler(priority = EventPriority.HIGH)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();

        // Spectate cleanup
        spectateService.handleTargetDeath(player);

        // Staff mode protection
        if (staffModeService.isInStaffMode(player.getUniqueId())) {
            event.getDrops().clear();
            event.setKeepInventory(true);
            event.setKeepLevel(true);
        }
    }
}
