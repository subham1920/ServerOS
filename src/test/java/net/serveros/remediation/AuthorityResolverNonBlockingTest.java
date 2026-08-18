package net.serveros.remediation;

import net.serveros.ServerOSPlugin;
import net.serveros.core.authority.DefaultAuthorityResolver;
import net.serveros.core.module.ModuleManager;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Regression Test Suite for BUG-P16-002: Non-Blocking Authority Resolution.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class AuthorityResolverNonBlockingTest {

    private ServerOSPlugin plugin;
    private Server server;
    private ModuleManager moduleManager;
    private RanksModule ranksModule;
    private RankService rankService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        moduleManager = mock(ModuleManager.class);
        ranksModule = mock(RanksModule.class);
        rankService = mock(RankService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getModuleManager()).thenReturn(moduleManager);
        when(moduleManager.getModule("ranks")).thenReturn(Optional.of(ranksModule));
        when(ranksModule.getRankService()).thenReturn(rankService);
    }

    @Test
    @DisplayName("[INTEGRATION] Authority resolution on uncached player does NOT block or invoke asynchronous join")
    void testUncachedAuthorityCheckDoesNotBlock() {
        UUID uncachedUuid = UUID.randomUUID();
        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(uncachedUuid);
        when(player.isOp()).thenReturn(false);
        when(player.getEffectivePermissions()).thenReturn(Set.of());

        // Cached rank returns default (weight 0) synchronously
        EffectiveRank defRank = new EffectiveRank("Internal", "default", "Default", 0, "", "", Map.of(), false, 0);
        when(rankService.getCachedPlayerEffectiveRank(uncachedUuid)).thenReturn(defRank);

        DefaultAuthorityResolver resolver = new DefaultAuthorityResolver(plugin);

        // Should return 0 instantly without calling getPlayerEffectiveRank() join
        int authority = resolver.getAuthority(player);
        assertEquals(0, authority);

        verify(rankService, never()).getPlayerEffectiveRank(any());
        verify(rankService, times(1)).getCachedPlayerEffectiveRank(uncachedUuid);
    }

    @Test
    @DisplayName("[INTEGRATION] Cached authority resolution returns accurate rank weight synchronously")
    void testCachedAuthorityResolution() {
        UUID adminUuid = UUID.randomUUID();
        Player admin = mock(Player.class);
        when(admin.getUniqueId()).thenReturn(adminUuid);
        when(admin.isOp()).thenReturn(false);
        when(admin.getEffectivePermissions()).thenReturn(Set.of());

        EffectiveRank adminRank = new EffectiveRank("Internal", "admin", "Admin", 800, "[Admin] ", "", Map.of(), false, 0);
        when(rankService.getCachedPlayerEffectiveRank(adminUuid)).thenReturn(adminRank);

        DefaultAuthorityResolver resolver = new DefaultAuthorityResolver(plugin);

        assertEquals(800, resolver.getAuthority(admin));
        assertEquals(800, resolver.getAuthority(adminUuid));
    }

    @Test
    @DisplayName("[INTEGRATION] Authority resolution works gracefully when RanksModule is disabled")
    void testRanksDisabledFallback() {
        when(moduleManager.getModule("ranks")).thenReturn(Optional.empty());

        Player player = mock(Player.class);
        when(player.getUniqueId()).thenReturn(UUID.randomUUID());
        when(player.isOp()).thenReturn(false);
        when(player.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(player, "serveros.authority.250", null, true)
        ));

        DefaultAuthorityResolver resolver = new DefaultAuthorityResolver(plugin);

        // Resolves from permission node 250 without RanksModule
        assertEquals(250, resolver.getAuthority(player));
    }

    @Test
    @DisplayName("[INTEGRATION] Numeric permission nodes override lower rank weights deterministically")
    void testPermissionAuthorityPrecedence() {
        UUID helperUuid = UUID.randomUUID();
        Player helper = mock(Player.class);
        when(helper.getUniqueId()).thenReturn(helperUuid);
        when(helper.isOp()).thenReturn(false);
        when(helper.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(helper, "serveros.authority.400", null, true)
        ));

        EffectiveRank helperRank = new EffectiveRank("Internal", "helper", "Helper", 100, "[Helper] ", "", Map.of(), false, 0);
        when(rankService.getCachedPlayerEffectiveRank(helperUuid)).thenReturn(helperRank);

        DefaultAuthorityResolver resolver = new DefaultAuthorityResolver(plugin);

        // 400 from permission node wins over 100 from rank
        assertEquals(400, resolver.getAuthority(helper));
    }
}
