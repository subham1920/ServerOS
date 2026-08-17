package net.serveros.modules.chat.integration;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.*;
import net.serveros.modules.staff.service.StaffChatService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ChatStaffIntegrationTest {

    private ServerOSPlugin plugin;
    private StaffChatService staffChatService;
    private ChatPipeline pipeline;
    private Player staffPlayer;
    private AsyncChatEvent event;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        staffChatService = mock(StaffChatService.class);
        staffPlayer = mock(Player.class);
        event = mock(AsyncChatEvent.class);

        MessageService messageService = mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        uuid = UUID.randomUUID();
        when(staffPlayer.getUniqueId()).thenReturn(uuid);
        when(staffPlayer.getName()).thenReturn("ModUser");
        when(staffPlayer.hasPermission("serveros.staff.chat")).thenReturn(true);

        when(event.getPlayer()).thenReturn(staffPlayer);
        when(event.message()).thenReturn(Component.text("Staff secret message"));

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
                staffChatService,
                null,
                sanitizer,
                mentionService,
                antiSpamService,
                channelService
        );
    }

    @Test
    @DisplayName("Should route to StaffChatService and cancel public chat event when staff toggle is active")
    void testStaffChatRouting() {
        when(staffChatService.isToggled(uuid)).thenReturn(true);

        ChatConfig config = ChatConfig.defaultDefaults();
        pipeline.process(event, config);

        verify(event).setCancelled(true);
        verify(staffChatService).broadcastStaffMessage(eq(staffPlayer), eq("Staff secret message"));
    }

    @Test
    @DisplayName("Should route to public chat when staff toggle is inactive")
    void testPublicChatWhenStaffUntoggled() {
        when(staffChatService.isToggled(uuid)).thenReturn(false);

        ChatConfig config = ChatConfig.defaultDefaults();
        pipeline.process(event, config);

        verify(event, never()).setCancelled(true);
        verify(staffChatService, never()).broadcastStaffMessage(any(), any());
        verify(event).renderer(any());
    }
}
