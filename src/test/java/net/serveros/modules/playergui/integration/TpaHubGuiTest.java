package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.tpa.TpaModule;
import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaType;
import net.serveros.modules.tpa.service.TpaService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class TpaHubGuiTest {

    private ServerOSPlugin plugin;
    private Player player;
    private PlayerHubIntegrationService integrationService;
    private TpaService tpaService;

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
        TpaModule tpaMod = Mockito.mock(TpaModule.class);
        when(tpaMod.getState()).thenReturn(net.serveros.api.module.ModuleState.ENABLED);
        this.tpaService = Mockito.mock(TpaService.class);
        when(tpaMod.getTpaService()).thenReturn(tpaService);

        TpaRequest incReq = new TpaRequest(UUID.randomUUID(), UUID.randomUUID(), "Sender", playerUuid, "NormalPlayer", TpaType.TO_PLAYER, System.currentTimeMillis(), System.currentTimeMillis() + 60000L);
        TpaRequest outReq = new TpaRequest(UUID.randomUUID(), playerUuid, "NormalPlayer", UUID.randomUUID(), "Target", TpaType.HERE, System.currentTimeMillis(), System.currentTimeMillis() + 60000L);

        when(tpaService.getIncomingRequests(playerUuid)).thenReturn(List.of(incReq));
        when(tpaService.getOutgoingRequests(playerUuid)).thenReturn(List.of(outReq));

        when(moduleManager.getModule("tpa")).thenReturn(Optional.of(tpaMod));
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        this.integrationService = new PlayerHubIntegrationService(plugin);
    }

    @Test
    @DisplayName("Should query pending incoming and outgoing TPA request counts correctly")
    void testTpaRequestCounts() {
        assertEquals(1, integrationService.getPendingIncomingTpaCount(player));
        assertEquals(1, integrationService.getPendingOutgoingTpaCount(player));
    }
}
