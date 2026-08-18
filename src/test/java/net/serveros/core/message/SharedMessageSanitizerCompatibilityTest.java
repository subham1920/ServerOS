package net.serveros.core.message;

import net.serveros.modules.chat.service.ChatMessageSanitizer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SharedMessageSanitizerCompatibilityTest {

    @Test
    @DisplayName("escapeAll escapes all MiniMessage formatting tags")
    void testEscapeAll() {
        String input = "<red>Hello <bold>World</bold>!</red>";
        String escaped = MessageSanitizer.escapeAll(input);
        assertTrue(escaped.contains("\\<red>"));
        assertTrue(escaped.contains("\\<bold>"));
    }

    @Test
    @DisplayName("stripDangerousTags removes exploit tags while preserving color and decorations")
    void testStripDangerousTags() {
        String input = "<red>Click <click:run_command:/op hacker>here</click> or <hover:show_text:'secret'>view</hover> for <bold>free rank</bold>!</red>";
        String sanitized = MessageSanitizer.stripDangerousTags(input);

        assertFalse(sanitized.contains("<click"));
        assertFalse(sanitized.contains("<hover"));
        assertFalse(sanitized.contains("/op hacker"));
        assertTrue(sanitized.contains("<red>Click here or view for <bold>free rank</bold>!</red>"));
    }

    @Test
    @DisplayName("translateLegacyColors converts & and § codes into Adventure MiniMessage tags")
    void testLegacyColorTranslation() {
        String input = "&aGreen &lBold &cRed §6Gold";
        String translated = MessageSanitizer.translateLegacyColors(input, true);

        assertEquals("<green>Green <bold>Bold <red>Red <gold>Gold", translated);
    }

    @Test
    @DisplayName("ChatMessageSanitizer compatibility: Unprivileged player input is fully escaped")
    void testChatMessageSanitizerUnprivileged() {
        ChatMessageSanitizer sanitizer = new ChatMessageSanitizer();
        Player player = mock(Player.class);
        when(player.hasPermission("serveros.chat.format.all")).thenReturn(false);
        when(player.hasPermission("serveros.chat.color")).thenReturn(false);
        when(player.hasPermission("serveros.chat.format")).thenReturn(false);

        String result = sanitizer.sanitize(player, "<red>Hey &aThere</red>");
        assertTrue(result.contains("\\<red>"));
        assertFalse(result.contains("<green>"));
    }

    @Test
    @DisplayName("ChatMessageSanitizer compatibility: Color-permitted player gets legacy translation and dangerous tags stripped")
    void testChatMessageSanitizerColorPermitted() {
        ChatMessageSanitizer sanitizer = new ChatMessageSanitizer();
        Player player = mock(Player.class);
        when(player.hasPermission("serveros.chat.format.all")).thenReturn(false);
        when(player.hasPermission("serveros.chat.color")).thenReturn(true);
        when(player.hasPermission("serveros.chat.format")).thenReturn(false);

        String result = sanitizer.sanitize(player, "&aHello <click:run_command:/stop>click</click>");
        assertEquals("<green>Hello click", result);
    }
}
