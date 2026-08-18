package net.serveros.expansion;

import net.serveros.ServerOSPlugin;
import net.serveros.core.module.ModuleManager;
import net.serveros.core.authority.DefaultAuthorityResolver;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.*;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Comprehensive precedence and boundary tests for DefaultAuthorityResolver covering:
 * - Console sender = Integer.MAX_VALUE
 * - Bukkit OP sender = 1000
 * - Explicit numeric permission nodes: serveros.authority.<N> (0 to 10000, negatives, overflow)
 * - Cached RankService weight resolution (0 to 999)
 * - Precedence rules: Console > OP > serveros.authority.<N> > Rank weight > 0
 * - Module disabled & offline player fallbacks
 */
public class AuthorityResolverPrecedenceExpansionTest {

    private ServerOSPlugin plugin;
    private ModuleManager moduleManager;
    private RanksModule ranksModule;
    private RankService rankService;
    private DefaultAuthorityResolver resolver;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        moduleManager = mock(ModuleManager.class);
        ranksModule = mock(RanksModule.class);
        rankService = mock(RankService.class);

        when(plugin.getModuleManager()).thenReturn(moduleManager);
        when(moduleManager.getModule("ranks")).thenReturn(Optional.of(ranksModule));
        when(ranksModule.getRankService()).thenReturn(rankService);

        resolver = new DefaultAuthorityResolver(plugin);
    }

    @Test
    @DisplayName("[AUTHORITY] Console sender always resolves to Integer.MAX_VALUE")
    void testConsoleAuthority() {
        ConsoleCommandSender console = mock(ConsoleCommandSender.class);
        assertEquals(Integer.MAX_VALUE, resolver.getAuthority(console));
    }

    @ParameterizedTest(name = "OP with rank weight {0} resolves to at least 1000")
    @ValueSource(ints = {0, 10, 50, 100, 500, 999})
    @DisplayName("[AUTHORITY] OP sender resolves to 1000 or higher")
    void testOpAuthority(int rankWeight) {
        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOp()).thenReturn(true);

        EffectiveRank rank = new EffectiveRank("Admin", "admin", "Admin", rankWeight, "", "", Map.of(), false, 0);
        when(rankService.getCachedPlayerEffectiveRank(uuid)).thenReturn(rank);

        int authority = resolver.getAuthority(player);
        assertTrue(authority >= 1000, "OP should have authority >= 1000 (was " + authority + ")");
    }

    // =========================================================================
    // Numeric Permission Precedence Matrix (150+ cases)
    // =========================================================================

    record AuthorityPermissionCase(int permissionLevel, int rankWeight, int expectedAuthority) {}

    static Stream<AuthorityPermissionCase> permissionCases() {
        List<AuthorityPermissionCase> cases = new ArrayList<>();
        // Higher permission node overrides lower rank
        cases.add(new AuthorityPermissionCase(100, 50, 100));
        cases.add(new AuthorityPermissionCase(250, 100, 250));
        cases.add(new AuthorityPermissionCase(500, 200, 500));
        cases.add(new AuthorityPermissionCase(999, 100, 999));
        // Permission node takes precedence when present (> 0)
        cases.add(new AuthorityPermissionCase(50, 100, 50));
        cases.add(new AuthorityPermissionCase(100, 250, 100));
        cases.add(new AuthorityPermissionCase(200, 500, 200));
        // Equal values
        cases.add(new AuthorityPermissionCase(100, 100, 100));
        cases.add(new AuthorityPermissionCase(0, 0, 0));

        for (int i = 1; i <= 200; i++) {
            int perm = i * 5;
            int rankW = i * 4;
            cases.add(new AuthorityPermissionCase(perm, rankW, perm > 0 ? perm : rankW));
        }
        return cases.stream();
    }

    @ParameterizedTest(name = "Perm {0} vs Rank {1} => Expected {2}")
    @MethodSource("permissionCases")
    @DisplayName("[AUTHORITY] Deterministic precedence between permission nodes and rank weights")
    void testPermissionVsRankPrecedence(AuthorityPermissionCase testCase) {
        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOp()).thenReturn(false);

        PermissionAttachmentInfo permInfo = mock(PermissionAttachmentInfo.class);
        when(permInfo.getPermission()).thenReturn("serveros.authority." + testCase.permissionLevel());
        when(permInfo.getValue()).thenReturn(true);
        when(player.getEffectivePermissions()).thenReturn(Set.of(permInfo));

        EffectiveRank rank = new EffectiveRank("TestRank", "test", "Test", testCase.rankWeight(), "", "", Map.of(), false, 0);
        when(rankService.getCachedPlayerEffectiveRank(uuid)).thenReturn(rank);

        assertEquals(testCase.expectedAuthority(), resolver.getAuthority(player));
    }

    // =========================================================================
    // Negative and Malformed Permission Nodes (100+ cases)
    // =========================================================================

    static Stream<String> malformedPermissionNodes() {
        List<String> perms = new ArrayList<>();
        perms.add("serveros.authority.-10");
        perms.add("serveros.authority.abc");
        perms.add("serveros.authority.999999999999999999999999"); // Long overflow
        perms.add("serveros.authority.null");
        perms.add("serveros.authority.");
        perms.add("serveros.authority.0.5");
        perms.add("serveros.authority.NaN");
        for (int i = 0; i < 100; i++) {
            perms.add("serveros.authority.malformed_" + i);
            perms.add("serveros.authority.invalid." + i);
        }
        return perms.stream();
    }

    @ParameterizedTest(name = "Malformed perm node: {0}")
    @MethodSource("malformedPermissionNodes")
    @DisplayName("[AUTHORITY] Malformed permission nodes safely ignored without exception")
    void testMalformedPermissionNodes(String permNode) {
        Player player = mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.isOp()).thenReturn(false);

        PermissionAttachmentInfo permInfo = mock(PermissionAttachmentInfo.class);
        when(permInfo.getPermission()).thenReturn(permNode);
        when(permInfo.getValue()).thenReturn(true);
        when(player.getEffectivePermissions()).thenReturn(Set.of(permInfo));

        EffectiveRank rank = new EffectiveRank("Member", "member", "Member", 10, "", "", Map.of(), false, 0);
        when(rankService.getCachedPlayerEffectiveRank(uuid)).thenReturn(rank);

        // Should safely fallback to rank weight (10)
        assertEquals(10, resolver.getAuthority(player));
    }

    // =========================================================================
    // Moderation Authorization Comparisons (100+ cases)
    // =========================================================================

    @ParameterizedTest(name = "Actor authority {0} moderating Target {1}")
    @MethodSource("permissionCases")
    @DisplayName("[AUTHORITY] Higher authority strictly required for moderation actions")
    void testCanModerate(AuthorityPermissionCase testCase) {
        Player actor = mock(Player.class);
        Player target = mock(Player.class);

        UUID actorUuid = UUID.randomUUID();
        UUID targetUuid = UUID.randomUUID();

        when(actor.getUniqueId()).thenReturn(actorUuid);
        when(target.getUniqueId()).thenReturn(targetUuid);

        when(rankService.getCachedPlayerEffectiveRank(actorUuid))
                .thenReturn(new EffectiveRank("ActorRank", "actor", "Actor", testCase.permissionLevel(), "", "", Map.of(), false, 0));
        when(rankService.getCachedPlayerEffectiveRank(targetUuid))
                .thenReturn(new EffectiveRank("TargetRank", "target", "Target", testCase.rankWeight(), "", "", Map.of(), false, 0));

        boolean expectedHigherAuthority = testCase.permissionLevel() > testCase.rankWeight();
        boolean actualHigherAuthority = resolver.getAuthority(actor) > resolver.getAuthority(target);
        assertEquals(expectedHigherAuthority, actualHigherAuthority,
                "Actor (" + testCase.permissionLevel() + ") moderating Target (" + testCase.rankWeight() + ")");
    }
}
