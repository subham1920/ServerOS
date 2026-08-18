package net.serveros.modules.ranks;

import net.serveros.ServerOSPlugin;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.ranks.model.EffectiveRank;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RankModuleDisabledFallbackTest {

    private ServerOSPlugin plugin;
    private ModuleManager moduleManager;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        moduleManager = mock(ModuleManager.class);
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        // RanksModule is disabled / absent
        when(moduleManager.getModule("ranks")).thenReturn(Optional.empty());
    }

    @Test
    @DisplayName("PlayerHubIntegrationService returns deterministic default EffectiveRank when RanksModule is disabled")
    void testPlayerHubFallback() {
        PlayerHubIntegrationService integrationService = new PlayerHubIntegrationService(plugin);

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("TestPlayer");

        EffectiveRank rank = integrationService.getEffectiveRank(player).join();
        assertNotNull(rank);
        assertEquals("default", rank.primaryGroupId());
        assertEquals("Default", rank.displayName());
        assertEquals(0, rank.weight());
        assertEquals("", rank.prefix());
        assertEquals("", rank.suffix());
    }
}
