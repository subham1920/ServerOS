package net.serveros.modules.chat.integration;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.*;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ChatMuteIntegrationTest {

    private ServerOSPlugin plugin;
    private PunishmentService punishmentService;
    private ChatPipeline pipeline;
    private Player player;
    private AsyncChatEvent event;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        punishmentService = mock(PunishmentService.class);
        player = mock(Player.class);
        event = mock(AsyncChatEvent.class);

        MessageService messageService = mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("MutedPlayer");

        when(event.getPlayer()).thenReturn(player);
        when(event.message()).thenReturn(Component.text("I am muted!"));

        ChatMessageSanitizer sanitizer = new ChatMessageSanitizer();
        ChatPreferencesService prefsService = mock(ChatPreferencesService.class);
        when(prefsService.getPreferences(uuid)).thenReturn(net.serveros.modules.chat.model.ChatPreferences.defaults(uuid));
        ChatIgnoreService ignoreService = new ChatIgnoreService(prefsService);
        MentionService mentionService = new MentionService(plugin, null, prefsService);
        ChatAntiSpamService antiSpamService = new ChatAntiSpamService();
        ChatChannelService channelService = new ChatChannelService(prefsService, ignoreService, null);

        pipeline = new ChatPipeline(
                plugin,
                punishmentService,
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
    @DisplayName("Should cancel AsyncChatEvent and notify player when active mute exists")
    void testMuteEnforcement() {
        when(punishmentService.isMuted(uuid)).thenReturn(true);
        Punishment mute = Punishment.create(uuid, "MutedPlayer", UUID.randomUUID(), "Admin", PunishmentType.MUTE, "Spamming", -1L);
        when(punishmentService.getActiveMute(uuid)).thenReturn(Optional.of(mute));

        ChatConfig config = ChatConfig.defaultDefaults();
        pipeline.process(event, config);

        verify(event).setCancelled(true);
        verify(plugin.getMessageService()).send(eq(player), eq("players.mute.chat-blocked"), any(), any());
    }

    @Test
    @DisplayName("Should allow chat when no active mute exists")
    void testUnmutedPlayerAllowed() {
        when(punishmentService.isMuted(uuid)).thenReturn(false);

        ChatConfig config = ChatConfig.defaultDefaults();
        pipeline.process(event, config);

        verify(event, never()).setCancelled(true);
        verify(event).renderer(any());
    }
}
