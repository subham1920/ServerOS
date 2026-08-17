package net.serveros.modules.chat.listener;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.serveros.modules.chat.service.ChatService;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Objects;

/**
 * Listener forwarding incoming AsyncChatEvents into the deterministic ServerOS ChatPipeline.
 */
public class ChatPipelineListener implements Listener {

    private final ChatService chatService;

    public ChatPipelineListener(ChatService chatService) {
        this.chatService = Objects.requireNonNull(chatService, "chatService cannot be null");
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onAsyncChat(AsyncChatEvent event) {
        if (!chatService.getConfig().enabled()) {
            return;
        }
        chatService.getPipeline().process(event, chatService.getConfig());
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        chatService.getPreferencesService().loadPreferences(player.getUniqueId());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        chatService.getAntiSpamService().evict(player.getUniqueId());
        chatService.getPreferencesService().evict(player.getUniqueId());
    }
}
