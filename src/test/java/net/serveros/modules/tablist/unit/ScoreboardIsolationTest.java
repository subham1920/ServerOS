package net.serveros.modules.tablist.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

class ScoreboardIsolationTest {

    @Test
    @DisplayName("Tablist module must never mutate or query player Scoreboard or Teams")
    void testScoreboardNeverTouched() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        TablistPlatformAdapter adapter = Mockito.mock(TablistPlatformAdapter.class);
        RankService rankService = Mockito.mock(RankService.class);
        Player player = Mockito.mock(Player.class);
        Scoreboard scoreboard = Mockito.mock(Scoreboard.class);

        UUID uuid = UUID.randomUUID();
        when(plugin.getMessageService()).thenReturn(new net.serveros.core.message.MessageService(plugin));
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("TestPlayer");
        when(player.isOnline()).thenReturn(true);
        when(player.getScoreboard()).thenReturn(scoreboard);

        EffectiveRank rank = new EffectiveRank("Internal", "admin", "Admin", 800, "[Admin] ", "", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(uuid)).thenReturn(CompletableFuture.completedFuture(rank));

        TablistService service = new TablistService(plugin, adapter, rankService, null, TablistConfig.defaultDefaults());
        service.updatePlayer(player);

        // Verify native player list order was set
        verify(adapter).setPlayerListOrder(eq(player), anyInt());
        verify(adapter).setPlayerListName(eq(player), any());

        // Verify Scoreboard was NEVER touched
        verify(player, never()).getScoreboard();
        verify(scoreboard, never()).registerNewTeam(any());
        verify(scoreboard, never()).getTeam(any());
    }
}
