package net.serveros.core.authority;

import net.serveros.ServerOSPlugin;
import net.serveros.core.module.ModuleManager;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Server;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthorityResolverPrecedenceTest {

    private ServerOSPlugin plugin;
    private Server server;
    private ModuleManager moduleManager;
    private PermissionService permissionService;
    private DefaultAuthorityResolver resolver;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        moduleManager = mock(ModuleManager.class);
        permissionService = mock(PermissionService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getModuleManager()).thenReturn(moduleManager);
        when(plugin.getPermissionService()).thenReturn(permissionService);

        resolver = new DefaultAuthorityResolver(plugin);
    }

    @Test
    @DisplayName("Console sender always resolves to Integer.MAX_VALUE")
    void testConsoleAuthority() {
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        assertEquals(Integer.MAX_VALUE, resolver.getAuthority(console));
    }

    @Test
    @DisplayName("OP player resolves to 1000 regardless of rank or lower permissions")
    void testOpPlayerAuthority() {
        Player player = mock(Player.class);
        when(player.isOp()).thenReturn(true);

        assertEquals(1000, resolver.getAuthority(player));
    }

    @Test
    @DisplayName("Multiple serveros.authority.<N> permissions resolve to the numerical maximum regardless of order")
    void testMultipleAuthorityPermissions() {
        Player player = mock(Player.class);
        when(player.isOp()).thenReturn(false);

        Set<PermissionAttachmentInfo> permissions = new LinkedHashSet<>();
        permissions.add(new PermissionAttachmentInfo(player, "serveros.authority.100", null, true));
        permissions.add(new PermissionAttachmentInfo(player, "serveros.authority.500", null, true));
        permissions.add(new PermissionAttachmentInfo(player, "serveros.authority.250", null, true));

        when(player.getEffectivePermissions()).thenReturn(permissions);

        assertEquals(500, resolver.getAuthority(player));
    }

    @Test
    @DisplayName("RankService weight is used when player has no explicit permission node and is not OP")
    void testRankServiceAuthority() {
        UUID uuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.isOp()).thenReturn(false);
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getEffectivePermissions()).thenReturn(Set.of());

        RanksModule ranksModule = mock(RanksModule.class);
        RankService rankService = mock(RankService.class);
        when(moduleManager.getModule("ranks")).thenReturn(Optional.of(ranksModule));
        when(ranksModule.getRankService()).thenReturn(rankService);

        EffectiveRank effectiveRank = new EffectiveRank(
                "Internal", "admin", "Admin", 750, "<red>[Admin]</red>", "", Map.of(), false, 0
        );
        when(rankService.getCachedPlayerEffectiveRank(uuid)).thenReturn(effectiveRank);
        when(rankService.getPlayerEffectiveRank(uuid)).thenReturn(CompletableFuture.completedFuture(effectiveRank));

        assertEquals(750, resolver.getAuthority(player));
    }

    @Test
    @DisplayName("Default authority resolves to 0 when no rank, OP, or permission is present")
    void testDefaultZeroAuthority() {
        Player player = mock(Player.class);
        when(player.isOp()).thenReturn(false);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.getEffectivePermissions()).thenReturn(Set.of());
        when(moduleManager.getModule("ranks")).thenReturn(Optional.empty());
        when(permissionService.getPrimaryGroup(player)).thenReturn("default");

        assertEquals(0, resolver.getAuthority(player));
    }

    @Test
    @DisplayName("hasAuthorityOver and hasAuthority threshold evaluations")
    void testAuthorityComparisons() {
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        Player actor = mock(Player.class);
        when(actor.isOp()).thenReturn(false);
        when(actor.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(actor, "serveros.authority.600", null, true)
        ));

        UUID targetUuid = UUID.randomUUID();
        Player target = mock(Player.class);
        when(target.isOp()).thenReturn(false);
        when(target.getUniqueId()).thenReturn(targetUuid);
        when(target.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(target, "serveros.authority.400", null, true)
        ));
        when(server.getPlayer(targetUuid)).thenReturn(target);

        assertTrue(resolver.hasAuthorityOver(console, targetUuid));
        assertTrue(resolver.hasAuthorityOver(actor, targetUuid));
        assertTrue(resolver.hasAuthorityOver(actor, 500));
        assertFalse(resolver.hasAuthorityOver(actor, 600)); // equal is not strictly over
        assertFalse(resolver.hasAuthorityOver(actor, 700));

        assertTrue(resolver.hasAuthority(actor, 600));
        assertTrue(resolver.hasAuthority(actor, 500));
        assertFalse(resolver.hasAuthority(actor, 700));
    }
}
