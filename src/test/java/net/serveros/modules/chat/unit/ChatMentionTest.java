package net.serveros.modules.chat.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ChatPreferencesService;
import net.serveros.modules.chat.service.MentionService;
import net.serveros.modules.chat.service.MentionService.MentionResult;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatMentionTest {

    private ServerOSPlugin plugin;
    private Server server;
    private VanishService vanishService;
    private ChatPreferencesService preferencesService;
    private MentionService mentionService;
    private Player sender;
    private Player steve;
    private Player alex;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        vanishService = mock(VanishService.class);
        preferencesService = mock(ChatPreferencesService.class);

        when(plugin.getServer()).thenReturn(server);

        sender = mock(Player.class);
        steve = mock(Player.class);
        alex = mock(Player.class);

        when(sender.getUniqueId()).thenReturn(UUID.randomUUID());
        when(sender.getName()).thenReturn("SenderUser");
        when(sender.hasPermission("serveros.chat.mentions")).thenReturn(true);

        when(steve.getUniqueId()).thenReturn(UUID.randomUUID());
        when(steve.getName()).thenReturn("Steve");
        when(steve.isOnline()).thenReturn(true);

        when(alex.getUniqueId()).thenReturn(UUID.randomUUID());
        when(alex.getName()).thenReturn("Alex");
        when(alex.isOnline()).thenReturn(true);

        when(server.getOnlinePlayers()).thenReturn((List) List.of(sender, steve, alex));
        when(server.getPlayerExact("Steve")).thenReturn(steve);
        when(server.getPlayerExact("Alex")).thenReturn(alex);
        when(server.getPlayerExact("SenderUser")).thenReturn(sender);

        when(preferencesService.getPreferences(any())).thenReturn(net.serveros.modules.chat.model.ChatPreferences.defaults(UUID.randomUUID()));

        mentionService = new MentionService(plugin, vanishService, preferencesService);
    }

    @Test
    @DisplayName("Should detect and highlight mention with trailing punctuation like @Steve,")
    void testMentionWithTrailingPunctuation() {
        ChatConfig config = ChatConfig.defaultDefaults();
        MentionResult result = mentionService.processMentions(sender, "Hey @Steve, check this out!", config);

        assertThat(result.mentionedPlayers()).containsExactly(steve);
        assertThat(result.formattedText()).contains("<yellow>@Steve</yellow>,");
    }

    @Test
    @DisplayName("Should detect mention case-insensitively like @steve!")
    void testMentionCaseInsensitive() {
        ChatConfig config = ChatConfig.defaultDefaults();
        MentionResult result = mentionService.processMentions(sender, "Good game @steve!", config);

        assertThat(result.mentionedPlayers()).containsExactly(steve);
        assertThat(result.formattedText()).contains("<yellow>@Steve</yellow>!");
    }

    @Test
    @DisplayName("Should detect mention wrapped in parentheses like (@Steve)")
    void testMentionParentheses() {
        ChatConfig config = ChatConfig.defaultDefaults();
        MentionResult result = mentionService.processMentions(sender, "Look at this (@Steve)", config);

        assertThat(result.mentionedPlayers()).containsExactly(steve);
        assertThat(result.formattedText()).contains("(<yellow>@Steve</yellow>)");
    }

    @Test
    @DisplayName("Should detect multiple different mentions in a single message")
    void testMultipleMentions() {
        ChatConfig config = ChatConfig.defaultDefaults();
        MentionResult result = mentionService.processMentions(sender, "Hey @Steve and @Alex ready?", config);

        assertThat(result.mentionedPlayers()).containsExactlyInAnyOrder(steve, alex);
        assertThat(result.formattedText()).contains("<yellow>@Steve</yellow>");
        assertThat(result.formattedText()).contains("<yellow>@Alex</yellow>");
    }

    @Test
    @DisplayName("Should not allow mentioning vanished player when sender lacks permission")
    void testVanishedMentionProtection() {
        when(vanishService.isVanished(steve)).thenReturn(true);
        when(vanishService.canSeeVanished(sender, 1000)).thenReturn(false);

        ChatConfig config = ChatConfig.defaultDefaults();
        MentionResult result = mentionService.processMentions(sender, "Hey @Steve where are you?", config);

        assertThat(result.mentionedPlayers()).isEmpty();
        assertThat(result.formattedText()).isEqualTo("Hey @Steve where are you?");
    }
}
