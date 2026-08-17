package net.serveros.modules.ranks.unit;

import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.InternalPermissionEngine;
import net.serveros.modules.ranks.service.RankInheritanceEngine;
import org.bukkit.command.CommandSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Collections;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class InternalPermissionPrecedenceTest {

    private InternalPermissionEngine engine;
    private CommandSender sender;

    @BeforeEach
    void setUp() {
        RankInheritanceEngine inheritanceEngine = new RankInheritanceEngine();
        this.engine = new InternalPermissionEngine(inheritanceEngine);
        this.sender = Mockito.mock(CommandSender.class);
        when(sender.isOp()).thenReturn(false);
        when(sender.hasPermission(Mockito.anyString())).thenReturn(false);
    }

    @Test
    @DisplayName("Step 1: Direct User Explicit Deny overrides Rank Allow")
    void testDirectUserDenyOverridesRankAllow() {
        Map<String, Boolean> userOverrides = Map.of("serveros.homes.use", false);
        Rank primaryRank = new Rank("vip", "VIP", "", "", 100, "", Set.of(),
                Map.of("serveros.homes.use", true), false, 0, 0);

        boolean result = engine.checkPermission(sender, "serveros.homes.use", userOverrides, primaryRank, null, Map.of());
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Step 2: Direct User Explicit Allow overrides Rank Deny")
    void testDirectUserAllowOverridesRankDeny() {
        Map<String, Boolean> userOverrides = Map.of("serveros.staff.chat", true);
        Rank primaryRank = new Rank("member", "Member", "", "", 0, "", Set.of(),
                Map.of("serveros.staff.chat", false), false, 0, 0);

        boolean result = engine.checkPermission(sender, "serveros.staff.chat", userOverrides, primaryRank, null, Map.of());
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Step 3: Primary Rank Explicit Deny overrides Inherited Parent Allow")
    void testPrimaryRankDenyOverridesInheritedAllow() {
        Rank parent = new Rank("vip", "VIP", "", "", 100, "", Set.of(),
                Map.of("serveros.teleport.unsafe", true), false, 0, 0);
        Rank child = new Rank("trial", "Trial", "", "", 50, "", Set.of("vip"),
                Map.of("serveros.teleport.unsafe", false), false, 0, 0);

        Map<String, Rank> allRanks = Map.of("vip", parent, "trial", child);

        boolean result = engine.checkPermission(sender, "serveros.teleport.unsafe", Collections.emptyMap(), child, null, allRanks);
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("Step 4 & 6: Inherited Parent Rank Allow resolves correctly")
    void testInheritedParentAllowResolves() {
        Rank parent = new Rank("admin", "Admin", "", "", 800, "", Set.of(),
                Map.of("serveros.admin.override", true), false, 0, 0);
        Rank child = new Rank("mod", "Mod", "", "", 500, "", Set.of("admin"),
                Map.of(), false, 0, 0);

        Map<String, Rank> allRanks = Map.of("admin", parent, "mod", child);

        boolean result = engine.checkPermission(sender, "serveros.admin.override", Collections.emptyMap(), child, null, allRanks);
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Step 7: Wildcard matching resolves sub-nodes")
    void testWildcardNodeResolution() {
        Rank rank = new Rank("builder", "Builder", "", "", 200, "", Set.of(),
                Map.of("serveros.warps.*", true), false, 0, 0);

        boolean result = engine.checkPermission(sender, "serveros.warps.tp.spawn", Collections.emptyMap(), rank, null, Map.of());
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Step 8: Default rank permissions apply when no higher node matches")
    void testDefaultRankFallback() {
        Rank defaultRank = new Rank("default", "Default", "", "", 0, "", Set.of(),
                Map.of("serveros.basic.chat", true), true, 0, 0);

        boolean result = engine.checkPermission(sender, "serveros.basic.chat", Collections.emptyMap(), null, defaultRank, Map.of());
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("Step 9: OP sender returns true when permission is undefined")
    void testOpSenderFallback() {
        when(sender.isOp()).thenReturn(true);
        boolean result = engine.checkPermission(sender, "serveros.unknown.perm", Collections.emptyMap(), null, null, Map.of());
        assertThat(result).isTrue();
    }
}
