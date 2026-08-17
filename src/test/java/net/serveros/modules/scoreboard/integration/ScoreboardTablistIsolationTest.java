package net.serveros.modules.scoreboard.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import net.serveros.modules.scoreboard.service.ScoreboardPreferenceService;
import net.serveros.modules.scoreboard.service.ScoreboardService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class ScoreboardTablistIsolationTest {

    @Test
    @DisplayName("Tablist and Scoreboard modules must run independently with zero cross-module pollution")
    void testIsolation() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        ScoreboardPlatformAdapter sbAdapter = Mockito.mock(ScoreboardPlatformAdapter.class);
        TablistPlatformAdapter tabAdapter = Mockito.mock(TablistPlatformAdapter.class);
        ScoreboardPreferenceService preferenceService = Mockito.mock(ScoreboardPreferenceService.class);
        Player player = Mockito.mock(Player.class);
        Scoreboard scoreboard = Mockito.mock(Scoreboard.class);
        Objective objective = Mockito.mock(Objective.class);
        World world = Mockito.mock(World.class);

        when(plugin.getMessageService()).thenReturn(new MessageService(plugin));

        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("IsoPlayer");
        when(player.isOnline()).thenReturn(true);
        when(player.getWorld()).thenReturn(world);
        when(player.getScoreboard()).thenReturn(scoreboard);
        when(world.getName()).thenReturn("world");

        when(preferenceService.isScoreboardEnabled(uuid)).thenReturn(true);
        when(sbAdapter.createScoreboard()).thenReturn(scoreboard);
        when(sbAdapter.registerSidebarObjective(any(), any(), any())).thenReturn(objective);

        ScoreboardService sbService = new ScoreboardService(
                plugin,
                sbAdapter,
                null,
                null,
                null,
                preferenceService,
                ScoreboardConfig.defaultDefaults()
        );

        TablistService tabService = new TablistService(
                plugin,
                tabAdapter,
                null,
                null,
                TablistConfig.defaultDefaults()
        );

        // 1. Run Tablist update
        tabService.updatePlayer(player);
        // Verify Tablist set playerListOrder and name, but NEVER touched scoreboard adapter
        verify(tabAdapter).setPlayerListName(eq(player), any());
        verify(tabAdapter).setPlayerListOrder(eq(player), anyInt());
        verify(sbAdapter, never()).setScoreLine(any(), anyInt(), anyInt(), any());

        // 2. Run Scoreboard update
        sbService.updatePlayer(player, true);
        // Verify Scoreboard set score lines, but NEVER called tablist adapter
        verify(sbAdapter).setScoreboard(eq(player), eq(scoreboard));
        verify(sbAdapter, atLeastOnce()).setScoreLine(eq(objective), anyInt(), anyInt(), any());
        verify(tabAdapter, times(1)).setPlayerListOrder(any(), anyInt()); // Only from tabService call earlier
    }
}
