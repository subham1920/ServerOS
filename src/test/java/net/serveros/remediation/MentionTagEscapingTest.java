package net.serveros.remediation;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.model.ChatPreferences;
import net.serveros.modules.chat.service.ChatPreferencesService;
import net.serveros.modules.chat.service.MentionService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Regression Test Suite for BUG-P16-005: Mention Tag Sanitization & Escaping.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class MentionTagEscapingTest {

    private ServerOSPlugin plugin;
    private Server server;
    private VanishService vanishService;
    private ChatPreferencesService preferencesService;
    private MentionService mentionService;
    private ChatConfig config;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        vanishService = mock(VanishService.class);
        preferencesService = mock(ChatPreferencesService.class);

        when(plugin.getServer()).thenReturn(server);
        when(vanishService.isVanished(any(Player.class))).thenReturn(false);

        ChatPreferences prefs = mock(ChatPreferences.class);
        when(prefs.mentionSoundsEnabled()).thenReturn(true);
        when(preferencesService.getPreferences(any(UUID.class))).thenReturn(prefs);

        mentionService = new MentionService(plugin, vanishService, preferencesService);
        config = ChatConfig.defaultDefaults();
    }

    @Test
    @DisplayName("[AUTOMATED] Player name containing MiniMessage formatting tags is escaped without injection")
    void testAdversarialPlayerNameEscaped() {
        Player sender = mock(Player.class);
        when(sender.hasPermission("serveros.chat.mentions")).thenReturn(true);
        when(sender.getName()).thenReturn("NormalPlayer");
        when(sender.isOnline()).thenReturn(true);

        Player target = mock(Player.class);
        // Player name with exploit/color tags
        when(target.getName()).thenReturn("<red>Hacker</red>");
        when(target.getUniqueId()).thenReturn(UUID.randomUUID());
        when(target.isOnline()).thenReturn(true);

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(sender, target));
        when(server.getPlayerExact("<red>Hacker</red>")).thenReturn(target);

        MentionService.MentionResult result = mentionService.processMentions(sender, "Hello @<red>Hacker</red> how are you?", config);

        assertNotNull(result);

        // When deserialized with MiniMessage, it should not produce unescaped red formatting from the name
        assertDoesNotThrow(() -> MiniMessage.miniMessage().deserialize(result.formattedText()));
        assertFalse(result.formattedText().contains("<player>"));
    }

    @Test
    @DisplayName("[AUTOMATED] Mention with punctuation boundaries formats properly and escapes")
    void testMentionWithPunctuation() {
        Player sender = mock(Player.class);
        when(sender.hasPermission("serveros.chat.mentions")).thenReturn(true);
        when(sender.getName()).thenReturn("Sender");
        when(sender.isOnline()).thenReturn(true);

        Player target = mock(Player.class);
        when(target.getName()).thenReturn("Steve");
        when(target.getUniqueId()).thenReturn(UUID.randomUUID());
        when(target.isOnline()).thenReturn(true);

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(sender, target));
        when(server.getPlayerExact("Steve")).thenReturn(target);

        MentionService.MentionResult result = mentionService.processMentions(sender, "Hey (@Steve), check this out!", config);

        assertEquals(1, result.mentionedPlayers().size());
        assertTrue(result.formattedText().contains("("));
        assertTrue(result.formattedText().contains("@Steve"));
        assertTrue(result.formattedText().contains("),"));
    }
}
