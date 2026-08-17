package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.gui.*;
import net.serveros.modules.playergui.model.DisabledFeatureBehavior;
import net.serveros.modules.playergui.model.PlayerHubConfig;
import net.serveros.modules.playergui.model.PlayerHubSection;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.playergui.service.PlayerHubSectionRegistry;
import net.serveros.modules.playergui.service.PlayerPreferencesFacadeService;
import org.bukkit.Material;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PlayerHubLayoutTest {

    private ServerOSPlugin plugin;
    private Player player;
    private PlayerHubGui hubGui;
    private PlayerHubSectionRegistry sectionRegistry;
    private PlayerHubIntegrationService integrationService;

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

        this.integrationService = new PlayerHubIntegrationService(plugin);
        this.sectionRegistry = new PlayerHubSectionRegistry();
        PlayerPreferencesFacadeService facade = new PlayerPreferencesFacadeService(plugin);

        PlayerInfoGui infoGui = new PlayerInfoGui(plugin, integrationService);
        PlayerRankInfoGui rankInfoGui = new PlayerRankInfoGui(plugin, integrationService);
        PlayerPreferencesGui prefsGui = new PlayerPreferencesGui(plugin, facade);
        ServerInfoGui serverInfoGui = new ServerInfoGui(plugin);
        TpaHubGui tpaHubGui = new TpaHubGui(plugin, integrationService);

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
    @DisplayName("Should build and wire 45-slot player hub layout and sub-GUIs cleanly")
    void testHubLayoutStructure() {
        assertNotNull(hubGui.getPlayerInfoGui());
        assertNotNull(hubGui.getRankInfoGui());
        assertNotNull(hubGui.getPreferencesGui());
        assertNotNull(hubGui.getServerInfoGui());
        assertNotNull(hubGui.getTpaHubGui());

        PlayerHubSection customSection = new PlayerHubSection(
                "shop",
                18,
                Material.EMERALD,
                "Shop",
                List.of("Server Shop"),
                "serveros.shop.use",
                null,
                ctx -> {}
        );
        sectionRegistry.registerSection(customSection);

        assertEquals(1, sectionRegistry.getAllSections().size());
        assertTrue(sectionRegistry.getSection("shop").isPresent());
    }

    @Test
    @DisplayName("Should correctly evaluate disabled feature behavior from configuration")
    void testDisabledFeatureBehavior() {
        PlayerHubConfig defaultCfg = PlayerHubConfig.loadFrom(null);
        assertEquals(5, defaultCfg.hubRows());
        assertEquals(DisabledFeatureBehavior.GRAY_OUT, defaultCfg.disabledFeatureBehavior());
    }
}
