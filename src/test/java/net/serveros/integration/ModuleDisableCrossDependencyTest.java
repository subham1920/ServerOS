package net.serveros.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.authority.DefaultAuthorityResolver;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ModuleDisableCrossDependencyTest {

    private ServerOSPlugin plugin;
    private ModuleManager moduleManager;
    private PlayerHubIntegrationService playerHubService;
    private DefaultAuthorityResolver authorityResolver;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        Server server = mock(Server.class);
        moduleManager = mock(ModuleManager.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        playerHubService = new PlayerHubIntegrationService(plugin);
        authorityResolver = new DefaultAuthorityResolver(plugin);
        when(plugin.getAuthorityResolver()).thenReturn(authorityResolver);
    }

    @Test
    @DisplayName("PlayerHubIntegrationService returns safe defaults when all modules are disabled")
    void testAllModulesDisabledInPlayerHub() {
        when(moduleManager.getModule(anyString())).thenReturn(Optional.empty());

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("Tester");

        assertEquals(0, playerHubService.getHomesCount(player));
        assertEquals(0, playerHubService.getHomesLimit(player));
        assertEquals(0, playerHubService.getAccessibleWarpsCount(player));
        assertEquals(0, playerHubService.getPendingIncomingTpaCount(player));
        assertEquals(0, playerHubService.getPendingOutgoingTpaCount(player));

        var rank = playerHubService.getEffectiveRank(player).join();
        assertNotNull(rank);
        assertEquals(0, rank.weight());
        assertEquals("default", rank.primaryGroupId());

        // Teleport actions must fail silently/safely without exception
        assertDoesNotThrow(() -> playerHubService.openHomesGui(player));
        assertDoesNotThrow(() -> playerHubService.teleportToSpawn(player));
    }

    @Test
    @DisplayName("AuthorityResolver operates normally when Ranks and Player Management modules are disabled")
    void testAuthorityWithDisabledModules() {
        when(moduleManager.getModule("ranks")).thenReturn(Optional.empty());
        when(moduleManager.getModule("player-management")).thenReturn(Optional.empty());

        Player player = mock(Player.class);
        when(player.isOp()).thenReturn(true);

        assertEquals(1000, authorityResolver.getAuthority(player));
    }
}
