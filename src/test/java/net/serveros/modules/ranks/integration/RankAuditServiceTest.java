package net.serveros.modules.ranks.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.ranks.service.RankAuditService;
import org.bukkit.command.ConsoleCommandSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RankAuditServiceTest {

    private StorageService storageService;
    private RankAuditService auditService;
    private ConsoleCommandSender console;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        this.storageService = Mockito.mock(StorageService.class);
        this.console = Mockito.mock(ConsoleCommandSender.class);

        when(plugin.getStorageService()).thenReturn(storageService);
        when(storageService.saveData(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));

        this.auditService = new RankAuditService(plugin);
    }

    @Test
    @DisplayName("Should persist structured audit record")
    void testAuditRecordPersistence() {
        auditService.log(console, "admin", "RANK_CREATED", "none", "Administrator").join();

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> mapCaptor = ArgumentCaptor.forClass(Map.class);
        verify(storageService).saveData(eq("rank-audit"), any(), mapCaptor.capture());

        Map<String, Object> captured = mapCaptor.getValue();
        assertThat(captured).containsEntry("actorUuid", "CONSOLE");
        assertThat(captured).containsEntry("targetId", "admin");
        assertThat(captured).containsEntry("action", "RANK_CREATED");
        assertThat(captured).containsEntry("newValue", "Administrator");
    }
}
