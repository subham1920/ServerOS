package net.serveros.core.authority;

import net.serveros.ServerOSPlugin;
import net.serveros.core.module.ModuleManager;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.ranks.service.RankAuthorizationService;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.utilities.service.UtilityAuthorizationService;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthorityResolverWithoutPlayerManagementTest {

    private ServerOSPlugin plugin;
    private Server server;
    private ModuleManager moduleManager;
    private PermissionService permissionService;
    private AuthorityResolver authorityResolver;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        moduleManager = mock(ModuleManager.class);
        permissionService = mock(PermissionService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getModuleManager()).thenReturn(moduleManager);
        when(plugin.getPermissionService()).thenReturn(permissionService);

        // PlayerManagementModule is NOT registered or enabled
        when(moduleManager.getModule("player-management")).thenReturn(Optional.empty());

        authorityResolver = new DefaultAuthorityResolver(plugin);
        when(plugin.getAuthorityResolver()).thenReturn(authorityResolver);
    }

    @Test
    @DisplayName("AuthorityResolver resolves correctly when PlayerManagementModule is disabled")
    void testResolverWithoutPlayerManagement() {
        Player player = mock(Player.class);
        when(player.isOp()).thenReturn(false);
        when(player.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(player, "serveros.authority.800", null, true)
        ));

        assertEquals(800, authorityResolver.getAuthority(player));
    }

    @Test
    @DisplayName("RankAuthorizationService operates safely when PlayerManagementModule is disabled")
    void testRankAuthorizationWithoutPlayerManagement() {
        RankAuthorizationService rankAuth = new RankAuthorizationService(plugin, authorityResolver);

        Player actor = mock(Player.class);
        when(actor.isOp()).thenReturn(false);
        when(actor.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(actor, "serveros.authority.500", null, true)
        ));

        assertTrue(rankAuth.canCreateRank(actor, 400));
        assertFalse(rankAuth.canCreateRank(actor, 500));
        assertFalse(rankAuth.canCreateRank(actor, 600));
    }

    @Test
    @DisplayName("SpawnAuthorizationService operates safely when PlayerManagementModule is disabled")
    void testSpawnAuthorizationWithoutPlayerManagement() {
        SpawnAuthorizationService spawnAuth = new SpawnAuthorizationService(plugin, authorityResolver);

        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        assertTrue(spawnAuth.canAdmin(console));
    }

    @Test
    @DisplayName("UtilityAuthorizationService operates safely when PlayerManagementModule is disabled")
    void testUtilityAuthorizationWithoutPlayerManagement() {
        UtilityAuthorizationService utilAuth = new UtilityAuthorizationService(plugin);

        Player staff = mock(Player.class);
        when(staff.isOp()).thenReturn(false);
        when(staff.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(staff, "serveros.authority.500", null, true)
        ));

        assertTrue(utilAuth.canExecuteSensitiveAction(staff, 300));
        assertFalse(utilAuth.canExecuteSensitiveAction(staff, 600));
    }
}
