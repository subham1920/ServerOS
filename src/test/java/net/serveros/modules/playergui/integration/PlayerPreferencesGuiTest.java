package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.chat.ChatModule;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatPreferences;
import net.serveros.modules.chat.service.ChatPreferencesService;
import net.serveros.modules.chat.service.ChatService;
import net.serveros.modules.playergui.gui.PlayerPreferencesGui;
import net.serveros.modules.playergui.service.PlayerPreferencesFacadeService;
import net.serveros.modules.scoreboard.ScoreboardModule;
import net.serveros.modules.scoreboard.service.ScoreboardPreferenceService;
import net.serveros.modules.tpa.TpaModule;
import net.serveros.modules.tpa.service.TpaService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PlayerPreferencesGuiTest {

    private ServerOSPlugin plugin;
    private Player player;
    private PlayerPreferencesGui preferencesGui;
    private PlayerPreferencesFacadeService facade;
    private ScoreboardPreferenceService scoreboardPrefService;
    private TpaService tpaService;
    private ChatPreferencesService chatPrefService;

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
        ScoreboardModule sbMod = Mockito.mock(ScoreboardModule.class);
        TpaModule tpaMod = Mockito.mock(TpaModule.class);
        ChatModule chatMod = Mockito.mock(ChatModule.class);

        when(sbMod.getState()).thenReturn(net.serveros.api.module.ModuleState.ENABLED);
        when(tpaMod.getState()).thenReturn(net.serveros.api.module.ModuleState.ENABLED);
        when(chatMod.getState()).thenReturn(net.serveros.api.module.ModuleState.ENABLED);

        this.scoreboardPrefService = Mockito.mock(ScoreboardPreferenceService.class);
        this.tpaService = Mockito.mock(TpaService.class);
        ChatService chatService = Mockito.mock(ChatService.class);
        this.chatPrefService = Mockito.mock(ChatPreferencesService.class);

        when(sbMod.getPreferenceService()).thenReturn(scoreboardPrefService);
        when(tpaMod.getTpaService()).thenReturn(tpaService);
        when(chatMod.getChatService()).thenReturn(chatService);
        when(chatService.getPreferencesService()).thenReturn(chatPrefService);

        when(scoreboardPrefService.isScoreboardEnabled(playerUuid)).thenReturn(true);
        when(tpaService.isTpaDisabled(playerUuid)).thenReturn(false);
        when(chatPrefService.getPreferences(playerUuid)).thenReturn(new ChatPreferences(playerUuid, ChatChannel.GLOBAL, true, Set.of()));

        when(moduleManager.getModule("scoreboard")).thenReturn(Optional.of(sbMod));
        when(moduleManager.getModule("tpa")).thenReturn(Optional.of(tpaMod));
        when(moduleManager.getModule("chat")).thenReturn(Optional.of(chatMod));
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        this.facade = new PlayerPreferencesFacadeService(plugin);
        this.preferencesGui = new PlayerPreferencesGui(plugin, facade);
    }

    @Test
    @DisplayName("Should query and toggle active module preferences correctly through facade")
    void testPreferenceFacadeDelegation() {
        assertTrue(facade.isScoreboardAvailable());
        assertTrue(facade.isScoreboardEnabled(player));

        assertTrue(facade.isTpaAvailable());
        assertTrue(facade.isTpaEnabled(player));

        assertTrue(facade.isChatAvailable());
        assertTrue(facade.isMentionsSoundEnabled(player));
        assertEquals(ChatChannel.GLOBAL, facade.getActiveChatChannel(player));

        facade.setScoreboardEnabled(player, false);
        verify(scoreboardPrefService).setScoreboardEnabled(player.getUniqueId(), false);

        facade.setTpaEnabled(player, false);
        verify(tpaService).toggleTeleport(player);

        facade.setMentionsSoundEnabled(player, false);
        verify(chatPrefService).setMentionSounds(player.getUniqueId(), false);

        ChatChannel next = facade.cycleChatChannel(player);
        assertEquals(ChatChannel.LOCAL, next);
        verify(chatPrefService).setActiveChannel(player.getUniqueId(), ChatChannel.LOCAL);

        assertNotNull(preferencesGui);
    }
}
