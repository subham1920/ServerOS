package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.core.authority.AuthorityResolver;
import net.serveros.core.authority.DefaultAuthorityResolver;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.ranks.service.RankAuthorizationService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Authority Escalation and Hierarchy Security Tests.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class AuthorityEscalationSecurityTest {

    private ServerOSPlugin plugin;
    private Server server;
    private AuthorityResolver authorityResolver;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        when(plugin.getServer()).thenReturn(server);

        authorityResolver = new DefaultAuthorityResolver(plugin);
        when(plugin.getAuthorityResolver()).thenReturn(authorityResolver);
    }

    @Test
    @DisplayName("[AUTOMATED] Equal authority staff cannot punish or moderate each other")
    void testEqualAuthorityPunishBlocked() {
        StaffAuthorityService staffAuth = new StaffAuthorityService(plugin);

        UUID actorUuid = UUID.randomUUID();
        Player actor = mock(Player.class);
        when(actor.getUniqueId()).thenReturn(actorUuid);
        when(actor.isOp()).thenReturn(false);
        when(actor.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(actor, "serveros.authority.500", null, true)
        ));

        UUID targetUuid = UUID.randomUUID();
        Player target = mock(Player.class);
        when(target.getUniqueId()).thenReturn(targetUuid);
        when(target.isOp()).thenReturn(false);
        when(target.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(target, "serveros.authority.500", null, true)
        ));
        when(server.getPlayer(targetUuid)).thenReturn(target);

        // Strict inequality: actor > target required
        assertFalse(staffAuth.canPunish(actor, targetUuid));
        assertFalse(authorityResolver.hasAuthorityOver(actor, targetUuid));
    }

    @Test
    @DisplayName("[AUTOMATED] Lower authority staff cannot punish or freeze higher authority staff")
    void testLowerAuthorityPunishBlocked() {
        StaffAuthorityService staffAuth = new StaffAuthorityService(plugin);

        UUID helperUuid = UUID.randomUUID();
        Player helper = mock(Player.class);
        when(helper.getUniqueId()).thenReturn(helperUuid);
        when(helper.isOp()).thenReturn(false);
        when(helper.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(helper, "serveros.authority.250", null, true)
        ));

        UUID adminUuid = UUID.randomUUID();
        Player admin = mock(Player.class);
        when(admin.getUniqueId()).thenReturn(adminUuid);
        when(admin.isOp()).thenReturn(false);
        when(admin.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(admin, "serveros.authority.900", null, true)
        ));
        when(server.getPlayer(adminUuid)).thenReturn(admin);

        assertFalse(staffAuth.canPunish(helper, adminUuid));
        assertFalse(authorityResolver.hasAuthorityOver(helper, adminUuid));
    }

    @Test
    @DisplayName("[INTEGRATION] Staff cannot create or assign ranks higher than or equal to their authority")
    void testRankEscalationBlocked() {
        RankAuthorizationService rankAuth = new RankAuthorizationService(plugin, authorityResolver);

        Player moderator = mock(Player.class);
        when(moderator.isOp()).thenReturn(false);
        when(moderator.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(moderator, "serveros.authority.500", null, true)
        ));

        UUID targetPlayerUuid = UUID.randomUUID();

        int targetHighWeight = 1000;
        int targetEqualWeight = 500;
        int targetLowerWeight = 100;

        assertFalse(rankAuth.canCreateRank(moderator, targetHighWeight));
        assertFalse(rankAuth.canCreateRank(moderator, targetEqualWeight));
        assertTrue(rankAuth.canCreateRank(moderator, targetLowerWeight));

        assertFalse(rankAuth.canAssignRank(moderator, targetPlayerUuid, targetHighWeight));
        assertFalse(rankAuth.canAssignRank(moderator, targetPlayerUuid, targetEqualWeight));
        assertTrue(rankAuth.canAssignRank(moderator, targetPlayerUuid, targetLowerWeight));
    }

    @Test
    @DisplayName("[AUTOMATED] Malformed, negative, or overflow authority permission nodes do not cause security breach")
    void testMalformedAuthorityNodes() {
        Player hostile = mock(Player.class);
        when(hostile.isOp()).thenReturn(false);
        when(hostile.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(hostile, "serveros.authority.-999", null, true),
                new PermissionAttachmentInfo(hostile, "serveros.authority.notanumber", null, true),
                new PermissionAttachmentInfo(hostile, "serveros.authority.999999999999999999999999999", null, true)
        ));

        // Malformed regex matches are ignored -> falls back to default 0
        assertEquals(0, authorityResolver.getAuthority(hostile));
    }
}
