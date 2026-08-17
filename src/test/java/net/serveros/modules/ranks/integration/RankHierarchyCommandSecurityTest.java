package net.serveros.modules.ranks.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.provider.RankProvider;
import net.serveros.modules.ranks.service.RankAuthorizationService;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class RankHierarchyCommandSecurityTest {

    private ServerOSPlugin plugin;
    private MessageService messageService;
    private RankAuthorizationService authService;
    private RankProvider provider;
    private RankService rankService;
    private Player modActor;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.messageService = Mockito.mock(MessageService.class);
        this.authService = Mockito.mock(RankAuthorizationService.class);
        this.provider = Mockito.mock(RankProvider.class);
        this.modActor = Mockito.mock(Player.class);

        when(plugin.getMessageService()).thenReturn(messageService);
        this.rankService = new RankService(plugin, authService, provider);
    }

    @Test
    @DisplayName("Should block moderator from assigning higher rank and send hierarchy restriction message")
    void testHierarchyBlockedRankAssignment() {
        UUID targetPlayer = UUID.randomUUID();
        Rank adminRank = new Rank("admin", "Admin", "", "", 800, "", java.util.Set.of(), java.util.Map.of(), false, 0, 0);

        when(provider.getRank("admin")).thenReturn(CompletableFuture.completedFuture(Optional.of(adminRank)));
        when(authService.canAssignRank(modActor, targetPlayer, 800)).thenReturn(false);

        boolean result = rankService.setPlayerRank(targetPlayer, "admin", 0L, modActor).join();

        assertThat(result).isFalse();
        verify(provider, never()).setPlayerRank(any(), any(), anyLong(), any());
        verify(messageService).send(eq(modActor), eq("ranks.hierarchy.cannot-assign-higher-rank"));
    }
}
