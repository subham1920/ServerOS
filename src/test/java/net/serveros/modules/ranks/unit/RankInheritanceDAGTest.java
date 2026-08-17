package net.serveros.modules.ranks.unit;

import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.RankInheritanceEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RankInheritanceDAGTest {

    @Test
    @DisplayName("Should resolve multi-level inheritance ordered by rank weight descending")
    void testMultiLevelInheritanceResolution() {
        RankInheritanceEngine engine = new RankInheritanceEngine();

        Rank defaultRank = new Rank("default", "Default", "", "", 0, "", Set.of(), Map.of(), true, 0, 0);
        Rank vip = new Rank("vip", "VIP", "", "", 100, "", Set.of("default"), Map.of(), false, 0, 0);
        Rank mod = new Rank("mod", "Mod", "", "", 500, "", Set.of("vip"), Map.of(), false, 0, 0);
        Rank admin = new Rank("admin", "Admin", "", "", 800, "", Set.of("mod"), Map.of(), false, 0, 0);

        Map<String, Rank> allRanks = Map.of(
                "default", defaultRank,
                "vip", vip,
                "mod", mod,
                "admin", admin
        );

        List<Rank> inherited = engine.resolveInheritedRanks(allRanks, admin);

        assertThat(inherited).extracting(Rank::id).containsExactly("mod", "vip", "default");
    }
}
