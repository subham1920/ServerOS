package net.serveros.modules.ranks.unit;

import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.RankInheritanceEngine;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RankCycleDetectionTest {

    @Test
    @DisplayName("Should detect and block direct and indirect inheritance cycles")
    void testCycleDetection() {
        RankInheritanceEngine engine = new RankInheritanceEngine();

        Rank rA = new Rank("a", "A", "", "", 100, "", Set.of("b"), Map.of(), false, 0, 0);
        Rank rB = new Rank("b", "B", "", "", 200, "", Set.of("c"), Map.of(), false, 0, 0);
        Rank rC = new Rank("c", "C", "", "", 300, "", Set.of(), Map.of(), false, 0, 0);

        Map<String, Rank> allRanks = Map.of("a", rA, "b", rB, "c", rC);

        // Self inheritance: A -> A
        assertThat(engine.canInherit(allRanks, "a", "a")).isFalse();

        // Safe addition: C inherits D (if D exists)
        Rank rD = new Rank("d", "D", "", "", 50, "", Set.of(), Map.of(), false, 0, 0);
        Map<String, Rank> withD = Map.of("a", rA, "b", rB, "c", rC, "d", rD);
        assertThat(engine.canInherit(withD, "c", "d")).isTrue();

        // Circular addition: C cannot inherit A because A -> B -> C -> A
        assertThat(engine.canInherit(allRanks, "c", "a")).isFalse();

        // Non-existent rank
        assertThat(engine.canInherit(allRanks, "c", "nonexistent")).isFalse();
    }
}
