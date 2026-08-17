package net.serveros.modules.spawn.listener;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnProtectionService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;

import java.util.Objects;

/**
 * Listener enforcing lightweight spawn radius protection against block breaks, block places, and PvP.
 */
public class SpawnProtectionListener implements Listener {

    private final ServerOSPlugin plugin;
    private final SpawnProtectionService protectionService;
    private final SpawnAuthorizationService authorizationService;

    public SpawnProtectionListener(ServerOSPlugin plugin, SpawnProtectionService protectionService, SpawnAuthorizationService authorizationService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.protectionService = Objects.requireNonNull(protectionService, "protectionService cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        if (!protectionService.isProtectionEnabled() || !protectionService.isPreventBlockBreak()) return;

        Player player = event.getPlayer();
        if (authorizationService.canBypassProtection(player)) return;

        if (protectionService.isProtectedLocation(event.getBlock().getLocation())) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "spawn.protection.blocked-break");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        if (!protectionService.isProtectionEnabled() || !protectionService.isPreventBlockPlace()) return;

        Player player = event.getPlayer();
        if (authorizationService.canBypassProtection(player)) return;

        if (protectionService.isProtectedLocation(event.getBlock().getLocation())) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "spawn.protection.blocked-place");
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPvp(EntityDamageByEntityEvent event) {
        if (!protectionService.isProtectionEnabled() || !protectionService.isPreventPvp()) return;

        if (event.getEntity() instanceof Player victim && event.getDamager() instanceof Player attacker) {
            if (authorizationService.canBypassProtection(attacker)) return;

            if (protectionService.isProtectedLocation(victim.getLocation()) || protectionService.isProtectedLocation(attacker.getLocation())) {
                event.setCancelled(true);
                plugin.getMessageService().send(attacker, "spawn.protection.blocked-pvp");
            }
        }
    }

    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!protectionService.isProtectionEnabled() || !protectionService.isPreventInteraction()) return;
        if (event.getClickedBlock() == null) return;

        Player player = event.getPlayer();
        if (authorizationService.canBypassProtection(player)) return;

        if (protectionService.isProtectedLocation(event.getClickedBlock().getLocation())) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "spawn.protection.blocked-interact");
        }
    }
}
