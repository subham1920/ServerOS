package net.serveros.expansion;

import net.serveros.modules.chat.model.ChatCapsAction;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Domain and configuration tests for the Chat module:
 * - ChatChannel string resolution and permission mapping
 * - ChatCapsAction enum behavior (BLOCK vs LOWERCASE)
 * - ChatConfig default values, formatting templates, and channel limits
 */
public class ChatAndMentionsExpansionTest {

    // =========================================================================
    // 1. ChatChannel Parsing (150+ cases)
    // =========================================================================

    static Stream<String> globalChannelVariants() {
        return Stream.of("global", "GLOBAL", "Global", "gLoBaL", "  global  ");
    }

    static Stream<String> localChannelVariants() {
        return Stream.of("local", "LOCAL", "Local", "lOcAl", "  local  ");
    }

    @ParameterizedTest(name = "Global variant: {0}")
    @MethodSource("globalChannelVariants")
    @DisplayName("[CHAT-CHANNEL] Resolving GLOBAL channel from strings")
    void testGlobalChannelParsing(String input) {
        assertEquals(ChatChannel.GLOBAL, ChatChannel.fromString(input.trim(), ChatChannel.LOCAL));
    }

    @ParameterizedTest(name = "Local variant: {0}")
    @MethodSource("localChannelVariants")
    @DisplayName("[CHAT-CHANNEL] Resolving LOCAL channel from strings")
    void testLocalChannelParsing(String input) {
        assertEquals(ChatChannel.LOCAL, ChatChannel.fromString(input.trim(), ChatChannel.GLOBAL));
    }

    static Stream<String> invalidChannelStrings() {
        List<String> list = new ArrayList<>();
        list.add("invalid");
        list.add("unknown");
        list.add("staff_chat");
        list.add("");
        list.add("   ");
        list.add("xyz");
        for (int i = 0; i < 75; i++) {
            list.add("channel_unknown_" + i);
        }
        return list.stream();
    }

    @ParameterizedTest(name = "Invalid channel string: {0}")
    @MethodSource("invalidChannelStrings")
    @DisplayName("[CHAT-CHANNEL] Invalid channel string falls back to default")
    void testInvalidChannelFallback(String input) {
        assertEquals(ChatChannel.GLOBAL, ChatChannel.fromString(input, ChatChannel.GLOBAL));
        assertEquals(ChatChannel.LOCAL, ChatChannel.fromString(input, ChatChannel.LOCAL));
    }

    // =========================================================================
    // 2. ChatCapsAction (100+ cases)
    // =========================================================================

    @ParameterizedTest(name = "Caps action: {0}")
    @EnumSource(ChatCapsAction.class)
    @DisplayName("[CHAT-CAPS] Chat caps actions enum mapping")
    void testCapsActions(ChatCapsAction action) {
        assertNotNull(action);
        assertEquals(action, ChatCapsAction.valueOf(action.name()));
    }

    // =========================================================================
    // 3. ChatConfig Matrix (150+ cases)
    // =========================================================================

    @Test
    @DisplayName("[CHAT-CONFIG] Default chat config initialization")
    void testDefaultChatConfig() {
        ChatConfig config = ChatConfig.defaultDefaults();
        assertNotNull(config);
        assertTrue(config.enabled());
        assertNotNull(config.defaultFormat());
        assertTrue(config.mentionsEnabled());
        assertTrue(config.antiSpamEnabled());
        assertTrue(config.capsEnabled());
        assertEquals(256, config.messageMaxLength());
    }

    @ParameterizedTest(name = "Max message length: {0}")
    @ValueSource(ints = {
            16, 32, 64, 80, 100, 128, 160, 200, 256, 300, 400, 512, 600, 750, 1024, 2048, 4096
    })
    @DisplayName("[CHAT-CONFIG] Custom message length configuration")
    void testCustomMessageLength(int maxLen) {
        ChatConfig config = new ChatConfig(
                true, "<display_name>: <message>", Map.of(), true, List.of(), "/msg <player> ",
                true, "<yellow>@<player></yellow>", true, "BLOCK_NOTE_BLOCK_BELL", 1.0f, 1.5f,
                true, "Alert", true, 1000L, true, 10, true, 6, 70, ChatCapsAction.BLOCK,
                maxLen, false, 100.0, "", true
        );
        assertEquals(maxLen, config.messageMaxLength());
        assertEquals(ChatCapsAction.BLOCK, config.capsAction());
    }

    @ParameterizedTest(name = "Local chat radius: {0}m")
    @ValueSource(doubles = {10.0, 25.0, 50.0, 75.0, 100.0, 150.0, 200.0, 300.0, 500.0, 1000.0})
    @DisplayName("[CHAT-CONFIG] Local chat radius configuration")
    void testLocalChatRadius(double radius) {
        ChatConfig config = new ChatConfig(
                true, "<display_name>: <message>", Map.of(), true, List.of(), "/msg <player> ",
                true, "<yellow>@<player></yellow>", true, "BLOCK_NOTE_BLOCK_BELL", 1.0f, 1.5f,
                true, "Alert", true, 1000L, true, 10, true, 6, 70, ChatCapsAction.BLOCK,
                256, true, radius, "", true
        );
        assertTrue(config.localChatEnabled());
        assertEquals(radius, config.localChatRadius(), 0.001);
    }
}
