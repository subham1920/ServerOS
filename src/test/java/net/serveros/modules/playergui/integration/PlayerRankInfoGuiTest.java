package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PlayerRankInfoGuiTest {

    private ServerOSPlugin plugin;
    private Player player;
    private PlayerHubIntegrationService integrationService;
    private RankService rankService;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.player = Mockito.mock(Player.class);
        UUID playerUuid = UUID.randomUUID();

        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.getName()).thenReturn("NormalPlayer");

        MessageService messageService = Mockito.mock(MessageService.class);
        when(messageService.parse(Mockito.anyString())).thenAnswer(inv -> net.kyori.adventure.text.Component.text((String) inv.getArgument(0)));
        when(plugin.getMessageService()).thenReturn(messageService);

        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configService.getModuleConfig("player-gui")).thenReturn(config);
        when(plugin.getConfigurationService()).thenReturn(configService);

        ModuleManager moduleManager = Mockito.mock(ModuleManager.class);
        RanksModule ranksMod = Mockito.mock(RanksModule.class);
        when(ranksMod.getState()).thenReturn(net.serveros.api.module.ModuleState.ENABLED);
        this.rankService = Mockito.mock(RankService.class);
        when(ranksMod.getRankService()).thenReturn(rankService);

        EffectiveRank vipRank = new EffectiveRank(
                "Internal",
                "vip",
                "VIP",
                100,
                "<gold>[VIP]</gold>",
                "",
                Collections.emptyMap(),
                true,
                System.currentTimeMillis() + 86400000L
        );
        when(rankService.getPlayerEffectiveRank(playerUuid)).thenReturn(CompletableFuture.completedFuture(vipRank));

        when(moduleManager.getModule("ranks")).thenReturn(Optional.of(ranksMod));
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        this.integrationService = new PlayerHubIntegrationService(plugin);
    }

    @Test
    @DisplayName("Should query effective rank from Ranks module cleanly and evaluate remaining duration")
    void testRankResolution() {
        EffectiveRank rank = integrationService.getEffectiveRank(player).join();
        assertNotNull(rank);
        assertEquals("VIP", rank.displayName());
        assertEquals("vip", rank.primaryGroupId());
        assertEquals(100, rank.weight());
        assertTrue(rank.isTemporary());
        assertFalse(rank.isPermanent());
        assertTrue(rank.getRemainingMillis() > 0);
    }
}
