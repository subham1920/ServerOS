package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PlayerInfoGuiTest {

    private ServerOSPlugin plugin;
    private Player player;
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
        when(world.getSpawnLocation()).thenReturn(new Location(world, 0, 64, 0));
        when(server.getWorld(worldUuid)).thenReturn(world);
        when(server.getWorld("world")).thenReturn(world);

        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getName()).thenReturn("NormalPlayer");
        when(player.getWorld()).thenReturn(world);
        when(player.getLocation()).thenReturn(new Location(world, 100, 64, 100));
        when(player.isOnline()).thenReturn(true);
        when(player.getPing()).thenReturn(25);
        when(player.getHealth()).thenReturn(20.0);
        when(player.getFoodLevel()).thenReturn(20);
        when(player.getGameMode()).thenReturn(GameMode.SURVIVAL);
        when(player.isFlying()).thenReturn(false);
        when(player.getFirstPlayed()).thenReturn(System.currentTimeMillis() - 86400000L);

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
    }

    @Test
    @DisplayName("Should extract self-facing profile information without throwing exceptions")
    void testSelfFacingProfileData() {
        String playtime = integrationService.getFormattedPlaytime(player);
        assertNotNull(playtime);
        assertTrue(integrationService.getVaultBalance(player).isEmpty());
    }
}
