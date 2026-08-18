package net.serveros.modules.players.listener;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Pre-login listener asynchronously checking and enforcing bans before player connection completes.
 */
public class PlayerLoginListener implements Listener {

    private final ServerOSPlugin plugin;
    private final PunishmentService punishmentService;
    private final ServerOSLogger logger;

    public PlayerLoginListener(ServerOSPlugin plugin, PunishmentService punishmentService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
        this.logger = new ServerOSLogger("Players:LoginEnforcement");
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPreLogin(AsyncPlayerPreLoginEvent event) {
        UUID uuid = event.getUniqueId();

        try {
            // Asynchronously load and evaluate authoritative punishments before allowing connection
            punishmentService.loadPunishments(uuid).join();

            Optional<Punishment> optBan = punishmentService.getActiveBan(uuid);
            if (optBan.isPresent()) {
                Punishment ban = optBan.get();
                Component banMessage = punishmentService.buildBanMessage(ban);
                event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, banMessage);
            }
        } catch (Exception e) {
            logger.severe("Critical error verifying punishments for connecting player " + event.getName() + " (" + uuid + "): " + e.getMessage(), e);
            // Fail-open policy to avoid server-wide lockouts during temporary storage issues
        }
    }
}
