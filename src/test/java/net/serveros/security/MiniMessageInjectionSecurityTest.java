package net.serveros.security;

import net.serveros.core.message.MessageSanitizer;
import net.serveros.modules.chat.service.ChatMessageSanitizer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial MiniMessage Exploit and Chat Tag Injection Security Tests.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class MiniMessageInjectionSecurityTest {

    @Test
    @DisplayName("[AUTOMATED] Strips dangerous command execution and hover injection tags")
    void testDangerousTagStripping() {
        String hostileInput = "Free items <click:run_command:/op hacker>CLICK</click> or <hover:show_text:'leak'>HOVER</hover>";
        String sanitized = MessageSanitizer.stripDangerousTags(hostileInput);

        assertFalse(sanitized.contains("<click"));
        assertFalse(sanitized.contains("<hover"));
        assertFalse(sanitized.contains("/op hacker"));
        assertTrue(sanitized.contains("Free items CLICK or HOVER"));
    }

    @Test
    @DisplayName("[AUTOMATED] Strips insertion, translatable, selector, nbt, score, and keybind tags")
    void testAdvancedTagStripping() {
        String payload = "<insertion:/eval>inject</insertion> <translatable:chat.type.admin/> <selector:@e> <nbt:block:x> <score:obj:test> <keybind:key.attack>";
        String sanitized = MessageSanitizer.stripDangerousTags(payload);

        assertFalse(sanitized.contains("<insertion"));
        assertFalse(sanitized.contains("<translatable"));
        assertFalse(sanitized.contains("<selector"));
        assertFalse(sanitized.contains("<nbt"));
        assertFalse(sanitized.contains("<score"));
        assertFalse(sanitized.contains("<keybind"));
    }

    @Test
    @DisplayName("[INTEGRATION] Unprivileged player cannot use color or formatting tags in chat")
    void testUnprivilegedChatSanitization() {
        ChatMessageSanitizer sanitizer = new ChatMessageSanitizer();
        Player player = mock(Player.class);
        when(player.hasPermission(anyString())).thenReturn(false);

        String message = "<red><bold>ADMIN MESSAGE</bold></red> &4&lFake Alert";
        String sanitized = sanitizer.sanitize(player, message);

        // Tags must be escaped
        assertTrue(sanitized.contains("\\<red>"));
        assertTrue(sanitized.contains("\\<bold>"));
        assertFalse(sanitized.contains("<dark_red>"));
    }

    @Test
    @DisplayName("[AUTOMATED] Handles massive payloads (100KB string) without CPU lockup or StackOverflow")
    void testMassivePayloadFuzzing() {
        StringBuilder large = new StringBuilder(100_000);
        for (int i = 0; i < 5000; i++) {
            large.append("<click:run_command:/stop><hover:show_text:'spam'>");
        }

        long start = System.currentTimeMillis();
        String result = MessageSanitizer.stripDangerousTags(large.toString());
        long elapsed = System.currentTimeMillis() - start;

        assertTrue(elapsed < 2000, "Sanitization must complete in under 2 seconds for 100KB payload");
        assertFalse(result.contains("<click"));
        assertFalse(result.contains("<hover"));
    }
}
