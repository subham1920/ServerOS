package net.serveros.modules.players.listener;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;

import java.util.Objects;

/**
 * Event listener providing invulnerability for players in Godmode or Frozen state.
 */
public class PlayerDamageListener implements Listener {

    private final PlayerUtilityService utilityService;
    private final PlayerFreezeService freezeService;

    public PlayerDamageListener(PlayerUtilityService utilityService, PlayerFreezeService freezeService) {
        this.utilityService = Objects.requireNonNull(utilityService, "utilityService cannot be null");
        this.freezeService = Objects.requireNonNull(freezeService, "freezeService cannot be null");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (event.getEntity() instanceof Player player) {
            if (utilityService.isGodMode(player.getUniqueId()) || freezeService.isFrozen(player)) {
                event.setCancelled(true);
            }
        }
    }
}
