package net.serveros.modules.utilities;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.utilities.listener.MaintenancePreLoginListener;
import net.serveros.modules.utilities.model.MaintenanceState;
import net.serveros.modules.utilities.service.MaintenanceService;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.util.UUID;

import static org.mockito.Mockito.*;

class MaintenancePreLoginListenerTest {

    private ServerOSPlugin plugin;
    private MaintenanceService maintenanceService;
    private MaintenancePreLoginListener listener;
    private MessageService messageService;
    private ConfigurationService configService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        maintenanceService = mock(MaintenanceService.class);
        messageService = mock(MessageService.class);
        configService = mock(ConfigurationService.class);

        when(plugin.getMessageService()).thenReturn(messageService);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(messageService.parse(anyString(), any(net.kyori.adventure.text.minimessage.tag.resolver.TagResolver.class))).thenReturn(Component.text("Maintenance Kick"));

        listener = new MaintenancePreLoginListener(plugin, maintenanceService);
    }

    @Test
    @DisplayName("Should disallow login when maintenance is enabled and player cannot bypass")
    void testDisallowUnauthorizedPlayer() {
        UUID uuid = UUID.randomUUID();
        AsyncPlayerPreLoginEvent event = mock(AsyncPlayerPreLoginEvent.class);
        when(event.getLoginResult()).thenReturn(AsyncPlayerPreLoginEvent.Result.ALLOWED);
        when(event.getUniqueId()).thenReturn(uuid);

        when(maintenanceService.isMaintenanceEnabled()).thenReturn(true);
        when(maintenanceService.canBypassMaintenance(uuid)).thenReturn(false);
        when(maintenanceService.getState()).thenReturn(MaintenanceState.of(true, "Upgrade", null, "Admin"));

        listener.onPreLogin(event);

        verify(maintenanceService).canBypassMaintenance(uuid);
        verify(event).disallow(eq(AsyncPlayerPreLoginEvent.Result.KICK_OTHER), any(Component.class));
    }

    @Test
    @DisplayName("Should allow login when player has bypass permission via UUID")
    void testAllowBypassedPlayer() {
        UUID uuid = UUID.randomUUID();
        AsyncPlayerPreLoginEvent event = mock(AsyncPlayerPreLoginEvent.class);
        when(event.getLoginResult()).thenReturn(AsyncPlayerPreLoginEvent.Result.ALLOWED);
        when(event.getUniqueId()).thenReturn(uuid);

        when(maintenanceService.isMaintenanceEnabled()).thenReturn(true);
        when(maintenanceService.canBypassMaintenance(uuid)).thenReturn(true);

        listener.onPreLogin(event);

        verify(maintenanceService).canBypassMaintenance(uuid);
        verify(event, never()).disallow(any(AsyncPlayerPreLoginEvent.Result.class), any(Component.class));
    }

    @Test
    @DisplayName("Should skip maintenance check if player is already disallowed (e.g. banned by Phase 4)")
    void testPreserveBanDisallow() {
        UUID uuid = UUID.randomUUID();
        AsyncPlayerPreLoginEvent event = mock(AsyncPlayerPreLoginEvent.class);
        when(event.getLoginResult()).thenReturn(AsyncPlayerPreLoginEvent.Result.KICK_BANNED);

        listener.onPreLogin(event);

        verify(maintenanceService, never()).isMaintenanceEnabled();
        verify(event, never()).disallow(any(AsyncPlayerPreLoginEvent.Result.class), any(Component.class));
    }
}
