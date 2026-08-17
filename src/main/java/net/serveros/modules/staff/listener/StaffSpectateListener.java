package net.serveros.modules.staff.listener;

import net.serveros.modules.staff.service.SpectateService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerToggleSneakEvent;

/**
 * Listener handling player input while spectating (e.g. shift/sneak to dismount spectator camera).
 */
public class StaffSpectateListener implements Listener {

    private final SpectateService spectateService;

    public StaffSpectateListener(SpectateService spectateService) {
        this.spectateService = spectateService;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onToggleSneak(PlayerToggleSneakEvent event) {
        Player player = event.getPlayer();
        if (event.isSneaking() && spectateService.isSpectating(player.getUniqueId())) {
            spectateService.stopSpectating(player);
        }
    }
}
