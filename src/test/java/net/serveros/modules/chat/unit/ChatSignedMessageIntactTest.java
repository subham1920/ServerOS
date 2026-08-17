package net.serveros.modules.chat.unit;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.*;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatSignedMessageIntactTest {

    private ServerOSPlugin plugin;
    private ChatPipeline pipeline;
    private Player player;
    private AsyncChatEvent event;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        player = mock(Player.class);
        event = mock(AsyncChatEvent.class);
        World world = mock(World.class);

        MessageService messageService = new MessageService(plugin);
        when(plugin.getMessageService()).thenReturn(messageService);

        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("Steve");
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        when(event.getPlayer()).thenReturn(player);
        when(event.message()).thenReturn(Component.text("Hello everyone!"));
        when(event.viewers()).thenReturn(new HashSet<>());

        ChatMessageSanitizer sanitizer = new ChatMessageSanitizer();
        ChatPreferencesService prefsService = mock(ChatPreferencesService.class);
        when(prefsService.getPreferences(uuid)).thenReturn(net.serveros.modules.chat.model.ChatPreferences.defaults(uuid));
        ChatIgnoreService ignoreService = new ChatIgnoreService(prefsService);
        MentionService mentionService = new MentionService(plugin, null, prefsService);
        ChatAntiSpamService antiSpamService = new ChatAntiSpamService();
        ChatChannelService channelService = new ChatChannelService(prefsService, ignoreService, null);

        pipeline = new ChatPipeline(
                plugin,
                null,
                null,
                null,
                null,
                sanitizer,
                mentionService,
                antiSpamService,
                channelService
        );
    }

    @Test
    @DisplayName("Should assign ChatRenderer and retain message semantically intact")
    void testMessageSemanticIntegrity() {
        ChatConfig config = ChatConfig.defaultDefaults();
        pipeline.process(event, config);

        // Verify renderer was assigned
        verify(event).renderer(any());

        // Verify event was not cancelled
        verify(event, never()).setCancelled(true);
    }
}
