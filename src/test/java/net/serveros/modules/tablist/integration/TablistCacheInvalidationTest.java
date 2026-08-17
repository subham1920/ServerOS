package net.serveros.modules.tablist.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class TablistCacheInvalidationTest {

    private ServerOSPlugin plugin;
    private TablistPlatformAdapter adapter;
    private RankService rankService;
    private TablistService service;
    private Player player;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.adapter = Mockito.mock(TablistPlatformAdapter.class);
        this.rankService = Mockito.mock(RankService.class);
        this.player = Mockito.mock(Player.class);
        World world = Mockito.mock(World.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));

        this.uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("TestPlayer");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        when(world.getName()).thenReturn("world");

        EffectiveRank rank1 = new EffectiveRank("Internal", "default", "Player", 0, "[Player] ", "", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(uuid)).thenReturn(CompletableFuture.completedFuture(rank1));

        this.service = new TablistService(plugin, adapter, rankService, null, TablistConfig.defaultDefaults());
    }

    @Test
    @DisplayName("Should re-evaluate rank formatting when updated after rank mutation")
    void testRankMutationReEvaluation() {
        service.updatePlayer(player);
        verify(adapter, times(1)).setPlayerListName(eq(player), any());

        // Simulate rank promotion
        EffectiveRank rank2 = new EffectiveRank("Internal", "admin", "Admin", 900, "[Admin] ", "", Map.of(), false, 0);
        when(rankService.getPlayerEffectiveRank(uuid)).thenReturn(CompletableFuture.completedFuture(rank2));

        service.invalidatePlayer(uuid);
        service.updatePlayer(player);

        verify(adapter, times(2)).setPlayerListName(eq(player), any());
        verify(adapter, times(2)).setPlayerListOrder(eq(player), anyInt());
    }
}
