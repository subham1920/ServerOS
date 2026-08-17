package net.serveros.modules.staff.listener;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.staff.service.StaffNotificationService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;

/**
 * Listener managing interaction locks, damage cancellation, mob target suppression,
 * and silent container interactions for vanished staff.
 */
public class StaffVanishListener implements Listener {

    private final ServerOSPlugin plugin;
    private final VanishService vanishService;
    private final StaffNotificationService notificationService;

    public StaffVanishListener(
            ServerOSPlugin plugin,
            VanishService vanishService,
            StaffNotificationService notificationService
    ) {
        this.plugin = plugin;
        this.vanishService = vanishService;
        this.notificationService = notificationService;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPickupItem(EntityPickupItemEvent event) {
        if (event.getEntity() instanceof Player player && vanishService.isVanished(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player && vanishService.isVanished(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamageByEntity(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player player && vanishService.isVanished(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onMobTarget(EntityTargetLivingEntityEvent event) {
        if (event.getTarget() instanceof Player player && vanishService.isVanished(player)) {
            event.setCancelled(true);
        }
    }
}
