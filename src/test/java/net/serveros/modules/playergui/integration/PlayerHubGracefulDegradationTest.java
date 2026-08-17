package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.playergui.service.PlayerPreferencesFacadeService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PlayerHubGracefulDegradationTest {

    private ServerOSPlugin plugin;
    private Player player;
    private PlayerHubIntegrationService integrationService;
    private PlayerPreferencesFacadeService facade;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.player = Mockito.mock(Player.class);
        UUID worldUuid = UUID.randomUUID();

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("NormalPlayer");
        when(player.isOnline()).thenReturn(true);
        when(player.getPing()).thenReturn(25);
        when(player.hasPermission(Mockito.anyString())).thenReturn(true);

        MessageService messageService = Mockito.mock(MessageService.class);
        when(messageService.parse(Mockito.anyString())).thenAnswer(inv -> net.kyori.adventure.text.Component.text((String) inv.getArgument(0)));
        when(plugin.getMessageService()).thenReturn(messageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("player-gui")).thenReturn(config);
        when(config.getString(Mockito.anyString(), Mockito.anyString())).thenAnswer(inv -> inv.getArgument(1));
        when(config.getInt(Mockito.anyString(), Mockito.anyInt())).thenAnswer(inv -> inv.getArgument(1));
        when(config.getBoolean(Mockito.anyString(), Mockito.anyBoolean())).thenAnswer(inv -> inv.getArgument(1));
        when(plugin.getConfigurationService()).thenReturn(configService);

        // All feature modules disabled / absent
        ModuleManager moduleManager = Mockito.mock(ModuleManager.class);
        when(moduleManager.getModule(Mockito.anyString())).thenReturn(Optional.empty());
        when(moduleManager.getModules()).thenReturn(List.of());
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        this.integrationService = new PlayerHubIntegrationService(plugin);
        this.facade = new PlayerPreferencesFacadeService(plugin);
    }

    @Test
    @DisplayName("Should return safe null-object fallbacks without throwing any NPEs when all feature modules are disabled")
    void testGracefulDegradationAcrossAllServices() {
        assertFalse(integrationService.isModuleEnabled("homes"));
        assertFalse(integrationService.isModuleEnabled("warps"));
        assertFalse(integrationService.isModuleEnabled("spawn"));
        assertFalse(integrationService.isModuleEnabled("tpa"));
        assertFalse(integrationService.isModuleEnabled("chat"));
        assertFalse(integrationService.isModuleEnabled("ranks"));
        assertFalse(integrationService.isModuleEnabled("scoreboard"));

        assertEquals(0, integrationService.getHomesCount(player));
        assertEquals(0, integrationService.getHomesLimit(player));
        assertEquals(0, integrationService.getAccessibleWarpsCount(player));
        assertEquals(0, integrationService.getPendingIncomingTpaCount(player));
        assertEquals(0, integrationService.getPendingOutgoingTpaCount(player));
        assertTrue(integrationService.getSpawnWorldName(player).isEmpty());
        assertTrue(integrationService.getVaultBalance(player).isEmpty());

        assertDoesNotThrow(() -> integrationService.teleportToSpawn(player));
        assertDoesNotThrow(() -> integrationService.openHomesGui(player));

        var rank = integrationService.getEffectiveRank(player).join();
        assertNotNull(rank);
        assertEquals("Default", rank.displayName());

        assertFalse(facade.isScoreboardAvailable());
        assertTrue(facade.isScoreboardEnabled(player));

        assertFalse(facade.isTpaAvailable());
        assertTrue(facade.isTpaEnabled(player));

        assertFalse(facade.isChatAvailable());
        assertTrue(facade.isMentionsSoundEnabled(player));
    }
}
