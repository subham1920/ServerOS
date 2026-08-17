package net.serveros.modules.chat.service;

import net.kyori.adventure.audience.Audience;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Service managing chat channel routing (Global, Local proximity) and single-pass viewer filtering.
 */
public class ChatChannelService {

    private final ChatPreferencesService preferencesService;
    private final ChatIgnoreService ignoreService;
    private final VanishService vanishService;

    public ChatChannelService(
            ChatPreferencesService preferencesService,
            ChatIgnoreService ignoreService,
            VanishService vanishService
    ) {
        this.preferencesService = Objects.requireNonNull(preferencesService, "preferencesService cannot be null");
        this.ignoreService = Objects.requireNonNull(ignoreService, "ignoreService cannot be null");
        this.vanishService = vanishService;
    }

    public ChatChannel getActiveChannel(Player player) {
        if (player == null) return ChatChannel.GLOBAL;
        return preferencesService.getPreferences(player.getUniqueId()).activeChannel();
    }

    public void setActiveChannel(Player player, ChatChannel channel) {
        if (player == null || channel == null) return;
        preferencesService.setActiveChannel(player.getUniqueId(), channel);
    }

    /**
     * Filters the raw audience viewer set in a single, high-performance pass.
     */
    public void filterViewers(
            Player sender,
            Set<Audience> viewers,
            ChatChannel channel,
            ChatConfig config
    ) {
        if (sender == null || viewers == null) return;

        boolean isLocal = channel == ChatChannel.LOCAL && config.localChatEnabled();
        double radiusSquared = config.localChatRadius() * config.localChatRadius();
        Location senderLoc = sender.getLocation();
        UUID senderUuid = sender.getUniqueId();

        Iterator<Audience> it = viewers.iterator();
        while (it.hasNext()) {
            Audience audience = it.next();
            if (!(audience instanceof Player viewer)) {
                // Keep console/non-player audiences
                continue;
            }

            // 1. Sender always receives their own message
            if (viewer.equals(sender)) {
                continue;
            }

            UUID viewerUuid = viewer.getUniqueId();
            boolean isSpy = viewer.hasPermission("serveros.chat.spy");

            // 2. Ignore List Check (Ignored viewers do not receive messages unless they are staff spy)
            if (!isSpy && config.ignoreEnabled() && ignoreService.isIgnored(viewerUuid, senderUuid)) {
                it.remove();
                continue;
            }

            // 3. Vanish Check (If sender is vanished, only authorized viewers see the message)
            if (vanishService != null && vanishService.isVanished(sender)) {
                if (!vanishService.canSeeVanished(viewer, 1000)) {
                    it.remove();
                    continue;
                }
            }

            // 4. Local Proximity Chat Check
            if (isLocal && !isSpy) {
                Location viewerLoc = viewer.getLocation();
                if (senderLoc.getWorld() == null || viewerLoc.getWorld() == null
                        || !senderLoc.getWorld().equals(viewerLoc.getWorld())
                        || senderLoc.distanceSquared(viewerLoc) > radiusSquared) {
                    it.remove();
                }
            }
        }
    }
}
