package net.serveros.modules.ranks.unit;

import net.serveros.modules.ranks.service.InternalPermissionEngine;
import net.serveros.modules.ranks.service.RankInheritanceEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RankWildcardMatchingTest {

    @Test
    @DisplayName("Should generate hierarchical wildcard patterns correctly")
    void testWildcardPatternGeneration() {
        RankInheritanceEngine inheritanceEngine = new RankInheritanceEngine();
        InternalPermissionEngine engine = new InternalPermissionEngine(inheritanceEngine);

        List<String> patterns = engine.generateWildcardPatterns("serveros.homes.teleport.unsafe");

        assertThat(patterns).containsExactly(
                "serveros.homes.teleport.*",
                "serveros.homes.*",
                "serveros.*",
                "*"
        );
    }
}
