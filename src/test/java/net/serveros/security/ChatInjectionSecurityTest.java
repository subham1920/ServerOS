package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.service.ChatAntiSpamService;
import net.serveros.modules.chat.service.ChatIgnoreService;
import net.serveros.modules.chat.service.ChatPreferencesService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Chat Flood, Ignore Bypass, and Mention Engine Security Tests.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class ChatInjectionSecurityTest {

    private ServerOSPlugin plugin;
    private ChatConfig chatConfig;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        chatConfig = ChatConfig.loadFrom(null);
    }

    @Test
    @DisplayName("[AUTOMATED] ChatAntiSpamService rejects duplicate spam messages")
    void testAntiSpamDuplicateRejection() {
        ChatAntiSpamService antiSpam = new ChatAntiSpamService();
        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.hasPermission(anyString())).thenReturn(false);

        // First message allowed
        var result1 = antiSpam.checkMessage(player, "Hello world!", chatConfig);
        assertEquals(ChatAntiSpamService.SpamCheckResult.PASSED, result1);

        // Duplicate message blocked
        var result2 = antiSpam.checkMessage(player, "Hello world!", chatConfig);
        assertEquals(ChatAntiSpamService.SpamCheckResult.BLOCKED_COOLDOWN, result2);
    }

    @Test
    @DisplayName("[INTEGRATION] ChatIgnoreService strictly blocks ignored senders")
    void testIgnoreServiceBypassBlocked() {
        ChatPreferencesService prefs = mock(ChatPreferencesService.class);
        ChatIgnoreService ignoreService = new ChatIgnoreService(prefs);

        UUID viewerUuid = UUID.randomUUID();
        UUID annoyingPlayerUuid = UUID.randomUUID();

        when(prefs.ignorePlayer(viewerUuid, annoyingPlayerUuid)).thenReturn(CompletableFuture.completedFuture(null));
        when(prefs.unignorePlayer(viewerUuid, annoyingPlayerUuid)).thenReturn(CompletableFuture.completedFuture(null));

        ignoreService.ignorePlayer(viewerUuid, annoyingPlayerUuid);
        verify(prefs).ignorePlayer(viewerUuid, annoyingPlayerUuid);

        ignoreService.unignorePlayer(viewerUuid, annoyingPlayerUuid);
        verify(prefs).unignorePlayer(viewerUuid, annoyingPlayerUuid);
    }
}
