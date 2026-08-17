package net.serveros.modules.players.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.punishment.model.ModerationResult;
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
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class PunishmentServiceConcurrencyTest {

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
        when(playerConfig.getBoolean(any(), eq(true))).thenReturn(false);

        Map<String, Map<String, Object>> mockStorage = new ConcurrentHashMap<>();

        when(storageService.loadData(eq("punishments"), any())).thenAnswer(inv -> {
            String key = inv.getArgument(1);
            return CompletableFuture.completedFuture(Optional.ofNullable(mockStorage.get(key)));
        });

        when(storageService.saveData(eq("punishments"), any(), any())).thenAnswer(inv -> {
            String key = inv.getArgument(1);
            Map<String, Object> data = inv.getArgument(2);
            mockStorage.put(key, data);
            return CompletableFuture.completedFuture(null);
        });

        punishmentService = new PunishmentService(plugin, authorityService);
    }

    @Test
    @DisplayName("Should handle 50 concurrent punishment operations without data loss or exceptions")
    void shouldHandleConcurrentPunishments() throws Exception {
        UUID targetUuid = UUID.randomUUID();
        int count = 50;
        ExecutorService executor = Executors.newFixedThreadPool(10);
        List<Future<ModerationResult>> futures = new ArrayList<>();

        for (int i = 0; i < count; i++) {
            final int index = i;
            futures.add(executor.submit(() ->
                    punishmentService.punish(console, targetUuid, "Player", PunishmentType.WARN, "Warn " + index, -1L).get()
            ));
        }

        for (Future<ModerationResult> f : futures) {
            assertEquals(ModerationResult.SUCCESS, f.get(5, TimeUnit.SECONDS));
        }

        executor.shutdown();
        assertEquals(count, punishmentService.getActiveWarningCount(targetUuid));
    }
}
