package net.serveros.security;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.modules.players.listener.PlayerLoginListener;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.utilities.listener.MaintenancePreLoginListener;
import net.serveros.modules.utilities.service.MaintenanceService;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Maintenance Lockdown Bypass Security Tests.
 * Verification Class: [INTEGRATION] & [AUTOMATED]
 */
class MaintenanceBypassSecurityTest {

    private ServerOSPlugin plugin;
    private PunishmentService punishmentService;
    private MaintenanceService maintenanceService;
    private PlayerLoginListener loginListener;
    private MaintenancePreLoginListener maintenanceListener;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        punishmentService = mock(PunishmentService.class);
        maintenanceService = mock(MaintenanceService.class);
        MessageService messageService = mock(MessageService.class);
        ConfigurationService configService = mock(ConfigurationService.class);

        when(plugin.getMessageService()).thenReturn(messageService);
        when(plugin.getConfigurationService()).thenReturn(configService);

        loginListener = new PlayerLoginListener(plugin, punishmentService);
        maintenanceListener = new MaintenancePreLoginListener(plugin, maintenanceService);
    }

    private AsyncPlayerPreLoginEvent createMockEvent(UUID uuid, String name) {
        AsyncPlayerPreLoginEvent event = mock(AsyncPlayerPreLoginEvent.class);
        when(event.getUniqueId()).thenReturn(uuid);
        when(event.getName()).thenReturn(name);

        final AsyncPlayerPreLoginEvent.Result[] result = {AsyncPlayerPreLoginEvent.Result.ALLOWED};
        when(event.getLoginResult()).thenAnswer(inv -> result[0]);
        doAnswer(inv -> {
            result[0] = inv.getArgument(0);
            return null;
        }).when(event).disallow(any(AsyncPlayerPreLoginEvent.Result.class), any(Component.class));

        return event;
    }

    @Test
    @DisplayName("[INTEGRATION] Maintenance bypass permission never allows a banned player to log in")
    void testBannedPlayerCannotBypassViaMaintenancePermission() {
        UUID uuid = UUID.randomUUID();
        AsyncPlayerPreLoginEvent event = createMockEvent(uuid, "BannedPlayerWithBypass");

        Punishment ban = new Punishment(
                UUID.randomUUID(), uuid, "BannedPlayerWithBypass", UUID.randomUUID(), "Console",
                PunishmentType.BAN, "Cheating", System.currentTimeMillis(), -1L, true, null, null, 0L
        );

        when(punishmentService.loadPunishments(uuid)).thenReturn(CompletableFuture.completedFuture(null));
        when(punishmentService.getActiveBan(uuid)).thenReturn(Optional.of(ban));
        when(punishmentService.buildBanMessage(ban)).thenReturn(Component.text("Banned!"));

        when(maintenanceService.isMaintenanceEnabled()).thenReturn(true);
        when(maintenanceService.canBypassMaintenance(uuid)).thenReturn(true); // Player holds bypass perm

        // Step 1: Ban Check (NORMAL priority)
        loginListener.onPreLogin(event);
        assertEquals(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, event.getLoginResult());

        // Step 2: Maintenance Check (HIGH priority, ignoreCancelled=true)
        maintenanceListener.onPreLogin(event);

        // Crucial security assertion: Result remains KICK_BANNED, never ALLOWED
        assertEquals(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, event.getLoginResult());
    }
}
