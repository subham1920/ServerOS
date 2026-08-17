package net.serveros.modules.utilities;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.utilities.service.BroadcastService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

class BroadcastServiceTest {

    private ServerOSPlugin plugin;
    private MessageService messageService;
    private BroadcastService broadcastService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        messageService = mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);
        when(messageService.parse(anyString())).thenReturn(Component.empty());

        broadcastService = new BroadcastService(plugin);
    }

    @Test
    @DisplayName("Should sanitize dangerous click and hover tags for regular senders")
    void testSanitization() {
        String dangerous = "Click <click:run_command:'/op hacker'>HERE</click> to get rewards!";
        String sanitized = broadcastService.sanitizeMessage(dangerous, false);

        assertFalse(sanitized.contains("<click"));
        assertFalse(sanitized.contains("</click>"));
        assertEquals("Click HERE to get rewards!", sanitized);
    }

    @Test
    @DisplayName("Should allow interactive tags when allowInteractive is true")
    void testAllowInteractive() {
        String interactive = "Click <click:run_command:'/help'>HERE</click> for help";
        String kept = broadcastService.sanitizeMessage(interactive, true);

        assertEquals(interactive, kept);
    }
}
