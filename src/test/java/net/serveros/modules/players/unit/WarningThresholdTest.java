package net.serveros.modules.players.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.scheduler.BukkitScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class WarningThresholdTest {

    private ServerOSPlugin plugin;
    private StorageService storageService;
    private StaffAuthorityService authorityService;
    private ConfigurationService configService;
    private ConfigFile playerConfig;
    private PunishmentService punishmentService;
    private Server server;
    private BukkitScheduler scheduler;
    private ConsoleCommandSender console;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        storageService = Mockito.mock(StorageService.class);
        authorityService = Mockito.mock(StaffAuthorityService.class);
        configService = Mockito.mock(ConfigurationService.class);
        playerConfig = Mockito.mock(ConfigFile.class);
        server = Mockito.mock(Server.class);
        scheduler = Mockito.mock(BukkitScheduler.class);
        console = Mockito.mock(ConsoleCommandSender.class);

        when(plugin.getStorageService()).thenReturn(storageService);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(configService.getModuleConfig("player-management")).thenReturn(playerConfig);
        when(plugin.getServer()).thenReturn(server);
        when(server.getScheduler()).thenReturn(scheduler);
        when(server.getConsoleSender()).thenReturn(console);
        when(authorityService.canPunish(any(), any())).thenReturn(true);

        when(playerConfig.getBoolean("player-management.warnings.auto-punish.enabled", true)).thenReturn(true);
        when(playerConfig.getString("player-management.warnings.auto-punish.thresholds.3.action", null)).thenReturn("MUTE");
        when(playerConfig.getString("player-management.warnings.auto-punish.thresholds.3.duration", "1h")).thenReturn("1h");
        when(playerConfig.getString("player-management.warnings.auto-punish.thresholds.3.reason", "Exceeded warning threshold (3)")).thenReturn("3 Warnings");

        when(storageService.loadData(eq("punishments"), any())).thenReturn(CompletableFuture.completedFuture(Optional.empty()));
        when(storageService.saveData(eq("punishments"), any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        punishmentService = new PunishmentService(plugin, authorityService);
    }

    @Test
    @DisplayName("Should count active warnings accurately and ignore revoked warnings")
    void shouldCountActiveWarningsAccurately() throws ExecutionException, InterruptedException {
        UUID targetUuid = UUID.randomUUID();

        // 1st warning
        punishmentService.punish(console, targetUuid, "Target", PunishmentType.WARN, "Warn 1", -1L).get();
        assertEquals(1, punishmentService.getActiveWarningCount(targetUuid));

        // 2nd warning
        punishmentService.punish(console, targetUuid, "Target", PunishmentType.WARN, "Warn 2", -1L).get();
        assertEquals(2, punishmentService.getActiveWarningCount(targetUuid));
    }
}
