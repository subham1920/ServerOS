package net.serveros.modules.ranks.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.provider.RankProvider;
import net.serveros.modules.ranks.service.RankAuthorizationService;
import net.serveros.modules.ranks.service.RankService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class ProviderSeparationSecurityTest {

    @Test
    @DisplayName("Provider switching cleanly switches authoritative source and clears caches")
    void testProviderSeparationAndCacheClearing() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        RankAuthorizationService authService = Mockito.mock(RankAuthorizationService.class);

        RankProvider internalProvider = Mockito.mock(RankProvider.class);
        when(internalProvider.getProviderName()).thenReturn("Internal");

        RankProvider luckPermsProvider = Mockito.mock(RankProvider.class);
        when(luckPermsProvider.getProviderName()).thenReturn("LuckPerms");

        UUID player = UUID.randomUUID();

        EffectiveRank internalRank = new EffectiveRank("Internal", "member", "Member", 0, "", "", Map.of(), false, 0);
        EffectiveRank lpRank = new EffectiveRank("LuckPerms", "admin", "Admin", 800, "[Admin] ", "", Map.of(), false, 0);

        when(internalProvider.getPlayerEffectiveRank(player)).thenReturn(CompletableFuture.completedFuture(internalRank));
        when(luckPermsProvider.getPlayerEffectiveRank(player)).thenReturn(CompletableFuture.completedFuture(lpRank));

        RankService service = new RankService(plugin, authService, internalProvider);

        assertThat(service.getPlayerEffectiveRank(player).join().providerName()).isEqualTo("Internal");
        assertThat(service.getPlayerEffectiveRank(player).join().primaryGroupId()).isEqualTo("member");

        // Switch to LuckPerms
        service.setProvider(luckPermsProvider);

        assertThat(service.getPlayerEffectiveRank(player).join().providerName()).isEqualTo("LuckPerms");
        assertThat(service.getPlayerEffectiveRank(player).join().primaryGroupId()).isEqualTo("admin");
        assertThat(service.getPlayerEffectiveRank(player).join().weight()).isEqualTo(800);
    }
}
