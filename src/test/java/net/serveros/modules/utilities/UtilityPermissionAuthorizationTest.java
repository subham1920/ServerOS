package net.serveros.modules.utilities;

import net.serveros.ServerOSPlugin;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.utilities.service.UtilityAuthorizationService;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class UtilityPermissionAuthorizationTest {

    private ServerOSPlugin plugin;
    private Server server;
    private PermissionService permService;
    private UtilityAuthorizationService authService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        permService = mock(PermissionService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getPermissionService()).thenReturn(permService);

        authService = new UtilityAuthorizationService(plugin);
    }

    @Test
    @DisplayName("Console and OP should always have full authorization")
    void testConsoleAndOp() {
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        assertTrue(authService.hasPermission(console, "serveros.utilities.admin"));
        assertTrue(authService.canExecuteSensitiveAction(console, 1000));

        Player op = mock(Player.class);
        when(op.isOp()).thenReturn(true);
        assertTrue(authService.hasPermission(op, "serveros.utilities.maintenance"));
        assertTrue(authService.canExecuteSensitiveAction(op, 900));
    }

    @Test
    @DisplayName("Player permission delegation")
    void testPlayerPermissionDelegation() {
        Player player = mock(Player.class);
        when(player.isOp()).thenReturn(false);
        when(permService.hasPermission(player, "serveros.utilities.time")).thenReturn(true);
        when(permService.hasPermission(player, "serveros.utilities.restart")).thenReturn(false);

        assertTrue(authService.hasPermission(player, "serveros.utilities.time"));
        assertFalse(authService.hasPermission(player, "serveros.utilities.restart"));
    }
}
