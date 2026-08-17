package net.serveros.modules.ranks.listener;

import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Listener managing player connection caching and expiration evaluation.
 */
public class RankPlayerListener implements Listener {

    private final RankService rankService;

    public RankPlayerListener(RankService rankService) {
        this.rankService = rankService;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        // Warm up and evaluate expiration on join
        rankService.getPlayerEffectiveRank(player.getUniqueId());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        rankService.invalidatePlayerCache(player.getUniqueId());
    }
}
