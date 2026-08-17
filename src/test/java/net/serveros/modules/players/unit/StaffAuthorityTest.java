package net.serveros.modules.players.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.players.authority.StaffAuthorityService;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class StaffAuthorityTest {

    private ServerOSPlugin plugin;
    private PermissionService permissionService;
    private Server server;
    private StaffAuthorityService authorityService;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        permissionService = Mockito.mock(PermissionService.class);
        server = Mockito.mock(Server.class);

        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(plugin.getServer()).thenReturn(server);

        authorityService = new StaffAuthorityService(plugin);
    }

    @Test
    @DisplayName("Console should always have infinite authority and be able to punish anyone")
    void consoleShouldAlwaysHaveMaximumAuthority() {
        ConsoleCommandSender console = Mockito.mock(ConsoleCommandSender.class);
        UUID targetUuid = UUID.randomUUID();

        assertTrue(authorityService.canPunish(console, targetUuid));
    }

    @Test
    @DisplayName("Higher staff should be able to punish lower staff, but not equal or higher staff")
    void shouldEnforceStaffHierarchy() {
        Player admin = Mockito.mock(Player.class);
        UUID adminUuid = UUID.randomUUID();
        when(admin.getUniqueId()).thenReturn(adminUuid);
        when(admin.isOp()).thenReturn(false);
        when(server.getPlayer(adminUuid)).thenReturn(admin);
        when(permissionService.getPrimaryGroup(admin)).thenReturn("admin"); // Weight 900

        Player moderator = Mockito.mock(Player.class);
        UUID modUuid = UUID.randomUUID();
        when(moderator.getUniqueId()).thenReturn(modUuid);
        when(moderator.isOp()).thenReturn(false);
        when(server.getPlayer(modUuid)).thenReturn(moderator);
        when(permissionService.getPrimaryGroup(moderator)).thenReturn("moderator"); // Weight 500

        Player regularPlayer = Mockito.mock(Player.class);
        UUID playerUuid = UUID.randomUUID();
        when(regularPlayer.getUniqueId()).thenReturn(playerUuid);
        when(regularPlayer.isOp()).thenReturn(false);
        when(server.getPlayer(playerUuid)).thenReturn(regularPlayer);
        when(permissionService.getPrimaryGroup(regularPlayer)).thenReturn("default"); // Weight 0

        // Admin can punish mod & regular player
        assertTrue(authorityService.canPunish(admin, modUuid));
        assertTrue(authorityService.canPunish(admin, playerUuid));

        // Moderator can punish regular player
        assertTrue(authorityService.canPunish(moderator, playerUuid));

        // Moderator CANNOT punish admin (higher) or another moderator (equal)
        assertFalse(authorityService.canPunish(moderator, admin.getUniqueId()));
        assertFalse(authorityService.canPunish(moderator, modUuid));
    }
}
