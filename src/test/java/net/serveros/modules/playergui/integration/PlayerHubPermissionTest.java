package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.playergui.command.MenuCommand;
import net.serveros.modules.playergui.gui.PlayerHubGui;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.playergui.service.PlayerHubSectionRegistry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class PlayerHubPermissionTest {

    private ServerOSPlugin plugin;
    private MenuCommand command;
    private PlayerHubGui hubGui;
    private Player player;
    private CommandSender console;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.hubGui = Mockito.mock(PlayerHubGui.class);
        PlayerHubIntegrationService integrationService = Mockito.mock(PlayerHubIntegrationService.class);
        PlayerHubSectionRegistry sectionRegistry = new PlayerHubSectionRegistry();

        MessageService messageService = Mockito.mock(MessageService.class);
        when(messageService.parse(Mockito.anyString())).thenAnswer(inv -> net.kyori.adventure.text.Component.text((String) inv.getArgument(0)));
        when(plugin.getMessageService()).thenReturn(messageService);

        PermissionService permService = Mockito.mock(PermissionService.class);
        when(permService.hasPermission(Mockito.any(), Mockito.anyString())).thenReturn(true);
        when(plugin.getPermissionService()).thenReturn(permService);

        this.command = new MenuCommand(plugin, hubGui, integrationService, sectionRegistry);
        this.player = Mockito.mock(Player.class);
        this.console = Mockito.mock(CommandSender.class);
    }

    @Test
    @DisplayName("Should open player hub when executed by player with permission")
    void testMenuCommandPlayerExecution() {
        when(player.hasPermission("serveros.playergui.use")).thenReturn(true);

        boolean result = command.execute(player, "menu", new String[0]);
        assertTrue(result);
        verify(hubGui).open(player);
    }

    @Test
    @DisplayName("Should block console from opening GUI")
    void testConsoleExecutionBlocked() {
        boolean result = command.execute(console, "menu", new String[0]);
        assertTrue(result);
        verify(console).sendMessage(Mockito.any(net.kyori.adventure.text.Component.class));
        verify(hubGui, never()).open(Mockito.any());
    }

    @Test
    @DisplayName("Should allow debug subcommand when sender has admin permission")
    void testAdminDebugCommand() {
        when(player.hasPermission("serveros.playergui.admin")).thenReturn(true);

        boolean result = command.execute(player, "menu", new String[]{"debug"});
        assertTrue(result);
        verify(player, atLeastOnce()).sendMessage(Mockito.any(net.kyori.adventure.text.Component.class));
    }

    @Test
    @DisplayName("Should reject debug subcommand when sender lacks admin permission")
    void testAdminDebugCommandRejectedWithoutPerm() {
        when(player.hasPermission("serveros.playergui.admin")).thenReturn(false);

        boolean result = command.execute(player, "menu", new String[]{"debug"});
        assertTrue(result);
        verify(player).sendMessage(Mockito.any(net.kyori.adventure.text.Component.class));
    }
}
