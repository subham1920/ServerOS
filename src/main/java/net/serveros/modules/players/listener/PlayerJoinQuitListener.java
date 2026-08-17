package net.serveros.modules.players.listener;

import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;

/**
 * Event listener handling session start/quit, playtime tracking, and restoring flight/godmode flags.
 */
public class PlayerJoinQuitListener implements Listener {

    private final PlayerProfileService profileService;
    private final PunishmentService punishmentService;
    private final PlayerUtilityService utilityService;

    public PlayerJoinQuitListener(
            PlayerProfileService profileService,
            PunishmentService punishmentService,
            PlayerUtilityService utilityService
    ) {
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.utilityService = Objects.requireNonNull(utilityService, "utilityService cannot be null");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        // 1. Authoritative punishment evaluation & active cache update
        punishmentService.loadPunishments(player.getUniqueId());

        // 2. Profile tracking & state restoration
        profileService.handlePlayerJoin(player).thenAccept(profile -> {
            if (profile != null) {
                if (profile.flyMode()) {
                    player.setAllowFlight(true);
                }
                if (profile.godMode()) {
                    utilityService.setGodMode(player, true);
                }
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        profileService.handlePlayerQuit(event.getPlayer());
    }
}
