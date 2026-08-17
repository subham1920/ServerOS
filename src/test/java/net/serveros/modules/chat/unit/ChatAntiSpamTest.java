package net.serveros.modules.chat.unit;

import net.serveros.modules.chat.model.ChatCapsAction;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ChatAntiSpamService;
import net.serveros.modules.chat.service.ChatAntiSpamService.SpamCheckResult;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatAntiSpamTest {

    private ChatAntiSpamService antiSpamService;
    private Player player;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        antiSpamService = new ChatAntiSpamService();
        player = mock(Player.class);
        uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.hasPermission("serveros.chat.spam.bypass")).thenReturn(false);
    }

    @Test
    @DisplayName("Should block messages sent faster than the minimum interval")
    void testCooldownEnforcement() {
        ChatConfig config = ChatConfig.defaultDefaults();

        // 1st message -> Passed
        SpamCheckResult res1 = antiSpamService.checkMessage(player, "First message", config);
        assertThat(res1).isEqualTo(SpamCheckResult.PASSED);

        // 2nd message immediately -> Blocked by cooldown
        SpamCheckResult res2 = antiSpamService.checkMessage(player, "Second message", config);
        assertThat(res2).isEqualTo(SpamCheckResult.BLOCKED_COOLDOWN);
    }

    @Test
    @DisplayName("Should block identical repeated messages within time window")
    void testRepeatedMessageEnforcement() throws InterruptedException {
        ChatConfig config = new ChatConfig(
                true, "", java.util.Map.of(), false, java.util.List.of(), "",
                false, "", false, "", 1f, 1f, false, "",
                true, 10L, true, 10,
                false, 6, 70, ChatCapsAction.BLOCK,
                256, false, 100.0, "", true
        );

        // 1st message
        SpamCheckResult res1 = antiSpamService.checkMessage(player, "Hello world", config);
        assertThat(res1).isEqualTo(SpamCheckResult.PASSED);

        // Wait past 10ms cooldown
        Thread.sleep(20);

        // 2nd identical message -> Blocked repeated
        SpamCheckResult res2 = antiSpamService.checkMessage(player, "Hello world", config);
        assertThat(res2).isEqualTo(SpamCheckResult.BLOCKED_REPEATED);
    }

    @Test
    @DisplayName("Should enforce CAPS policy with BLOCK")
    void testCapsBlockPolicy() {
        ChatConfig config = new ChatConfig(
                true, "", java.util.Map.of(), false, java.util.List.of(), "",
                false, "", false, "", 1f, 1f, false, "",
                true, 0L, false, 10,
                true, 6, 70, ChatCapsAction.BLOCK,
                256, false, 100.0, "", true
        );

        SpamCheckResult result = antiSpamService.checkMessage(player, "HELLO EVERYONE WHAT IS UP", config);
        assertThat(result).isEqualTo(SpamCheckResult.BLOCKED_CAPS);
    }

    @Test
    @DisplayName("Should enforce CAPS policy with WARN")
    void testCapsWarnPolicy() {
        ChatConfig config = new ChatConfig(
                true, "", java.util.Map.of(), false, java.util.List.of(), "",
                false, "", false, "", 1f, 1f, false, "",
                true, 0L, false, 10,
                true, 6, 70, ChatCapsAction.WARN,
                256, false, 100.0, "", true
        );

        SpamCheckResult result = antiSpamService.checkMessage(player, "HELLO EVERYONE WHAT IS UP", config);
        assertThat(result).isEqualTo(SpamCheckResult.WARNED_CAPS);
    }

    @Test
    @DisplayName("Should enforce CAPS policy with ALLOW")
    void testCapsAllowPolicy() {
        ChatConfig config = new ChatConfig(
                true, "", java.util.Map.of(), false, java.util.List.of(), "",
                false, "", false, "", 1f, 1f, false, "",
                true, 0L, false, 10,
                true, 6, 70, ChatCapsAction.ALLOW,
                256, false, 100.0, "", true
        );

        SpamCheckResult result = antiSpamService.checkMessage(player, "HELLO EVERYONE WHAT IS UP", config);
        assertThat(result).isEqualTo(SpamCheckResult.PASSED);
    }

    @Test
    @DisplayName("Bypass permission should bypass all anti-spam checks")
    void testBypassPermission() {
        when(player.hasPermission("serveros.chat.spam.bypass")).thenReturn(true);
        ChatConfig config = ChatConfig.defaultDefaults();

        SpamCheckResult res1 = antiSpamService.checkMessage(player, "MSG 1", config);
        SpamCheckResult res2 = antiSpamService.checkMessage(player, "MSG 1", config);

        assertThat(res1).isEqualTo(SpamCheckResult.PASSED);
        assertThat(res2).isEqualTo(SpamCheckResult.PASSED);
    }
}
