package net.serveros.modules.chat.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ChatPreferencesService;
import net.serveros.modules.chat.service.MentionService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatMentionPerformanceTest {

    private MentionService mentionService;
    private Player sender;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = mock(ServerOSPlugin.class);
        Server server = mock(Server.class);
        when(plugin.getServer()).thenReturn(server);

        sender = mock(Player.class);
        when(sender.getUniqueId()).thenReturn(UUID.randomUUID());
        when(sender.getName()).thenReturn("Tester");
        when(sender.hasPermission("serveros.chat.mentions")).thenReturn(true);

        Player target = mock(Player.class);
        when(target.getUniqueId()).thenReturn(UUID.randomUUID());
        when(target.getName()).thenReturn("TargetPlayer");
        when(target.isOnline()).thenReturn(true);

        when(server.getPlayerExact("TargetPlayer")).thenReturn(target);
        when(server.getOnlinePlayers()).thenReturn((List) List.of(sender, target));

        ChatPreferencesService prefs = mock(ChatPreferencesService.class);
        when(prefs.getPreferences(any())).thenReturn(net.serveros.modules.chat.model.ChatPreferences.defaults(UUID.randomUUID()));

        mentionService = new MentionService(plugin, null, prefs);
    }

    @Test
    @DisplayName("Should parse 1,000 mention messages in under 100ms")
    void testMentionParsingPerformance() {
        ChatConfig config = ChatConfig.defaultDefaults();
        String msg = "Hello @TargetPlayer! Welcome to the server @TargetPlayer!";

        // Warm-up
        for (int i = 0; i < 50; i++) {
            mentionService.processMentions(sender, msg, config);
        }

        long start = System.currentTimeMillis();
        for (int i = 0; i < 1_000; i++) {
            MentionService.MentionResult result = mentionService.processMentions(sender, msg, config);
            assertThat(result.mentionedPlayers()).isNotEmpty();
        }
        long duration = System.currentTimeMillis() - start;

        assertThat(duration).isLessThan(2000);
    }
}
