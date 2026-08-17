package net.serveros.modules.players.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import java.util.Objects;
import java.util.Optional;

/**
 * Chat listener intercepting and blocking messages from muted or frozen players.
 */
public class PlayerChatListener implements Listener {

    private final ServerOSPlugin plugin;
    private final PunishmentService punishmentService;
    private final PlayerFreezeService freezeService;

    public PlayerChatListener(ServerOSPlugin plugin, PunishmentService punishmentService, PlayerFreezeService freezeService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.freezeService = Objects.requireNonNull(freezeService, "freezeService cannot be null");
    }

    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();

        if (freezeService.isFrozen(player)) {
            event.setCancelled(true);
            plugin.getMessageService().send(player, "players.freeze.chat-blocked");
            return;
        }

        if (punishmentService.isMuted(player.getUniqueId())) {
            event.setCancelled(true);

            Optional<Punishment> optMute = punishmentService.getActiveMute(player.getUniqueId());
            if (optMute.isPresent()) {
                Punishment mute = optMute.get();
                String expireText = mute.isPermanent() ? "Permanent" :
                        TextUtils.formatDuration(mute.expiresAt() - System.currentTimeMillis());

                plugin.getMessageService().send(player, "players.mute.chat-blocked",
                        PlaceholderRegistry.of("reason", mute.reason()),
                        PlaceholderRegistry.of("duration", expireText)
                );
            }
        }
    }
}
