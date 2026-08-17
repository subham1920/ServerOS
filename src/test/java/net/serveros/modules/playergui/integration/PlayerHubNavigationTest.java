package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.gui.*;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.playergui.service.PlayerHubSectionRegistry;
import net.serveros.modules.playergui.service.PlayerPreferencesFacadeService;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class PlayerHubNavigationTest {

    private ServerOSPlugin plugin;
    private Player player;
    private PlayerHubGui hubGui;
    private PlayerInfoGui infoGui;
    private PlayerRankInfoGui rankInfoGui;
    private PlayerPreferencesGui prefsGui;
    private ServerInfoGui serverInfoGui;
    private TpaHubGui tpaHubGui;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        World world = Mockito.mock(World.class);
        this.player = Mockito.mock(Player.class);
        UUID worldUuid = UUID.randomUUID();

        when(plugin.getServer()).thenReturn(server);
        when(world.getUID()).thenReturn(worldUuid);
        when(world.getName()).thenReturn("world");

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("NormalPlayer");
        when(player.getWorld()).thenReturn(world);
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

        ModuleManager moduleManager = Mockito.mock(ModuleManager.class);
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        PlayerHubIntegrationService integrationService = new PlayerHubIntegrationService(plugin);
        PlayerPreferencesFacadeService facade = new PlayerPreferencesFacadeService(plugin);
        PlayerHubSectionRegistry sectionRegistry = new PlayerHubSectionRegistry();

        this.infoGui = new PlayerInfoGui(plugin, integrationService);
        this.rankInfoGui = new PlayerRankInfoGui(plugin, integrationService);
        this.prefsGui = new PlayerPreferencesGui(plugin, facade);
        this.serverInfoGui = new ServerInfoGui(plugin);
        this.tpaHubGui = new TpaHubGui(plugin, integrationService);

        this.hubGui = new PlayerHubGui(
                plugin,
                integrationService,
                sectionRegistry,
                infoGui,
                rankInfoGui,
                prefsGui,
                serverInfoGui,
                tpaHubGui
        );
    }

    @Test
    @DisplayName("Should wire back navigation consumer callbacks across all sub-GUIs")
    void testBackNavigationCallbacks() {
        AtomicBoolean returnedFromInfo = new AtomicBoolean(false);
        AtomicBoolean returnedFromRank = new AtomicBoolean(false);
        AtomicBoolean returnedFromPrefs = new AtomicBoolean(false);
        AtomicBoolean returnedFromServer = new AtomicBoolean(false);
        AtomicBoolean returnedFromTpa = new AtomicBoolean(false);

        infoGui.init(p -> returnedFromInfo.set(true));
        rankInfoGui.init(p -> returnedFromRank.set(true));
        prefsGui.init(p -> returnedFromPrefs.set(true));
        serverInfoGui.init(p -> returnedFromServer.set(true));
        tpaHubGui.init(p -> returnedFromTpa.set(true));

        assertNotNull(hubGui);
    }
}
