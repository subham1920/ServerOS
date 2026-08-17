package net.serveros.modules.ranks.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.provider.InternalRankProvider;
import net.serveros.modules.ranks.service.*;
import org.bukkit.command.ConsoleCommandSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class InternalRankProviderTest {

    private StorageService storageService;
    private InternalRankProvider provider;
    private ConsoleCommandSender console;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        this.storageService = Mockito.mock(StorageService.class);
        this.console = Mockito.mock(ConsoleCommandSender.class);

        when(plugin.getStorageService()).thenReturn(storageService);
        when(storageService.saveData(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));
        when(storageService.deleteData(any(), any())).thenReturn(CompletableFuture.completedFuture(true));
        when(storageService.listKeys("ranks")).thenReturn(CompletableFuture.completedFuture(Collections.emptyList()));
        when(storageService.loadData(eq("rank-assignments"), any())).thenReturn(CompletableFuture.completedFuture(Optional.empty()));

        RankInheritanceEngine inheritanceEngine = new RankInheritanceEngine();
        InternalPermissionEngine permEngine = new InternalPermissionEngine(inheritanceEngine);
        RankExpirationService expService = new RankExpirationService(plugin);
        RankAuditService auditService = Mockito.mock(RankAuditService.class);
        UserPermissionService userPermService = Mockito.mock(UserPermissionService.class);

        this.provider = new InternalRankProvider(plugin, permEngine, inheritanceEngine, expService, auditService, userPermService);
        provider.init();
    }

    @Test
    @DisplayName("Should create rank, assign to player, and resolve effective rank")
    void testRankCreationAndAssignment() {
        Rank vip = new Rank("vip", "VIP Member", "[VIP] ", "", 100, "<green>",
                Set.of("default"), Map.of("serveros.homes.unlimited", true), false, 0, 0);

        boolean created = provider.createRank(vip, console).join();
        assertThat(created).isTrue();

        UUID playerUuid = UUID.randomUUID();
        boolean assigned = provider.setPlayerRank(playerUuid, "vip", 0L, console).join();
        assertThat(assigned).isTrue();

        EffectiveRank eff = provider.getPlayerEffectiveRank(playerUuid).join();
        assertThat(eff.primaryGroupId()).isEqualTo("vip");
        assertThat(eff.displayName()).isEqualTo("VIP Member");
        assertThat(eff.weight()).isEqualTo(100);
        assertThat(eff.prefix()).isEqualTo("[VIP] ");
    }

    @Test
    @DisplayName("Should prevent deletion of default rank")
    void testCannotDeleteDefaultRank() {
        boolean deleted = provider.deleteRank("default", null, console).join();
        assertThat(deleted).isFalse();
    }

    @Test
    @DisplayName("Should migrate assigned members when deleting a custom rank")
    void testDeleteRankWithMemberMigration() {
        Rank mod = new Rank("mod", "Moderator", "[Mod] ", "", 500, "<gold>",
                Set.of(), Map.of(), false, 0, 0);
        provider.createRank(mod, console).join();

        UUID modPlayer = UUID.randomUUID();
        provider.setPlayerRank(modPlayer, "mod", 0L, console).join();

        boolean deleted = provider.deleteRank("mod", "default", console).join();
        assertThat(deleted).isTrue();

        EffectiveRank eff = provider.getPlayerEffectiveRank(modPlayer).join();
        assertThat(eff.primaryGroupId()).isEqualTo("default");
    }
}
