package net.serveros.integration;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.modules.players.listener.PlayerLoginListener;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.utilities.listener.MaintenancePreLoginListener;
import net.serveros.modules.utilities.model.MaintenanceState;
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

class BanMaintenancePrecedenceTest {

    private ServerOSPlugin plugin;
    private PunishmentService punishmentService;
    private MaintenanceService maintenanceService;
    private MessageService messageService;
    private ConfigurationService configService;

    private PlayerLoginListener loginListener;
    private MaintenancePreLoginListener maintenanceListener;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        punishmentService = mock(PunishmentService.class);
        maintenanceService = mock(MaintenanceService.class);
        messageService = mock(MessageService.class);
        configService = mock(ConfigurationService.class);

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
    @DisplayName("Deterministic Pre-Login Pipeline: Banned player is disallowed by ban check and maintenance check does not overwrite")
    void testBannedPlayerDeniedBeforeMaintenance() {
        UUID uuid = UUID.randomUUID();
        AsyncPlayerPreLoginEvent event = createMockEvent(uuid, "BannedPlayer");

        Punishment ban = new Punishment(
                UUID.randomUUID(), uuid, "BannedPlayer", UUID.randomUUID(), "Console",
                PunishmentType.BAN, "Hacking", System.currentTimeMillis(), -1L, true, null, null, 0L
        );

        when(punishmentService.loadPunishments(uuid)).thenReturn(CompletableFuture.completedFuture(null));
        when(punishmentService.getActiveBan(uuid)).thenReturn(Optional.of(ban));
        when(punishmentService.buildBanMessage(ban)).thenReturn(Component.text("You are permanently banned."));

        // Maintenance is active and player even has bypass permission
        when(maintenanceService.isMaintenanceEnabled()).thenReturn(true);
        when(maintenanceService.canBypassMaintenance(uuid)).thenReturn(true);

        // Step 1: Ban Check (PlayerLoginListener at NORMAL)
        loginListener.onPreLogin(event);
        assertEquals(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, event.getLoginResult());

        // Step 2: Maintenance Check (MaintenancePreLoginListener at HIGH)
        maintenanceListener.onPreLogin(event);

        // Ban must NOT be overwritten by maintenance check or maintenance bypass
        assertEquals(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, event.getLoginResult());
    }

    @Test
    @DisplayName("Unbanned player without bypass is blocked by maintenance mode")
    void testUnbannedPlayerBlockedByMaintenance() {
        UUID uuid = UUID.randomUUID();
        AsyncPlayerPreLoginEvent event = createMockEvent(uuid, "NormalPlayer");

        when(punishmentService.loadPunishments(uuid)).thenReturn(CompletableFuture.completedFuture(null));
        when(punishmentService.getActiveBan(uuid)).thenReturn(Optional.empty());

        when(maintenanceService.isMaintenanceEnabled()).thenReturn(true);
        when(maintenanceService.canBypassMaintenance(uuid)).thenReturn(false);
        when(maintenanceService.getState()).thenReturn(MaintenanceState.of(true, "Scheduled Maintenance", UUID.randomUUID(), "Console"));

        when(configService.getModuleConfig("server-utilities")).thenReturn(null);
        when(messageService.parse(anyString(), any())).thenReturn(Component.text("Server under maintenance."));

        // Step 1: Ban Check
        loginListener.onPreLogin(event);
        assertEquals(AsyncPlayerPreLoginEvent.Result.ALLOWED, event.getLoginResult());

        // Step 2: Maintenance Check
        maintenanceListener.onPreLogin(event);
        assertEquals(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, event.getLoginResult());
    }

    @Test
    @DisplayName("Unbanned player with bypass is allowed to log in")
    void testUnbannedPlayerWithBypassAllowed() {
        UUID uuid = UUID.randomUUID();
        AsyncPlayerPreLoginEvent event = createMockEvent(uuid, "StaffPlayer");

        when(punishmentService.loadPunishments(uuid)).thenReturn(CompletableFuture.completedFuture(null));
        when(punishmentService.getActiveBan(uuid)).thenReturn(Optional.empty());

        when(maintenanceService.isMaintenanceEnabled()).thenReturn(true);
        when(maintenanceService.canBypassMaintenance(uuid)).thenReturn(true);

        // Step 1: Ban Check
        loginListener.onPreLogin(event);
        assertEquals(AsyncPlayerPreLoginEvent.Result.ALLOWED, event.getLoginResult());

        // Step 2: Maintenance Check
        maintenanceListener.onPreLogin(event);
        assertEquals(AsyncPlayerPreLoginEvent.Result.ALLOWED, event.getLoginResult());
    }
}
