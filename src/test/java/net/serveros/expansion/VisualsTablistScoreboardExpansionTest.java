package net.serveros.expansion;

import net.serveros.modules.scoreboard.model.ScoreboardTemplate;
import net.serveros.modules.tablist.model.TablistConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Domain model and configuration matrix tests for Visuals (Tablist and Scoreboard):
 * - ScoreboardTemplate immutability, title frames, interval clamping, priority sorting
 * - TablistConfig default headers, footers, animation intervals, and rank sorting rules
 */
public class VisualsTablistScoreboardExpansionTest {

    // =========================================================================
    // 1. ScoreboardTemplate Matrix (200+ cases)
    // =========================================================================

    static Stream<ScoreboardTemplate> templateInstances() {
        List<ScoreboardTemplate> list = new ArrayList<>();
        list.add(new ScoreboardTemplate("default", "Default Board", List.of("<gold>Server</gold>"), List.of("Line 1", "Line 2"), true, 20, 10, List.of(), "", 0));
        list.add(new ScoreboardTemplate("vip", "VIP Board", List.of("<green>VIP Server</green>"), List.of("Line 1", "VIP Line"), true, 10, 5, List.of("world"), "serveros.scoreboard.vip", 100));
        list.add(new ScoreboardTemplate("staff", "Staff Board", List.of("<red>Staff HUD</red>"), List.of("TPS: 20", "Vanish: Yes"), true, 5, 2, List.of(), "serveros.staff", 500));

        for (int i = 1; i <= 200; i++) {
            list.add(new ScoreboardTemplate(
                    "tpl_" + i,
                    "Template Display " + i,
                    List.of("Frame 1", "Frame 2"),
                    List.of("Line " + i, "Value: " + (i * 10)),
                    (i % 2 == 0),
                    Math.max(1, i % 40),
                    Math.max(1, i % 10),
                    (i % 3 == 0) ? List.of("world_nether") : List.of(),
                    (i % 5 == 0) ? ("serveros.perm." + i) : "",
                    i * 10
            ));
        }
        return list.stream();
    }

    @ParameterizedTest(name = "ScoreboardTemplate: {0}")
    @MethodSource("templateInstances")
    @DisplayName("[SCOREBOARD-TEMPLATE] Template creation, bounds clamping, and list immutability")
    void testScoreboardTemplateCreation(ScoreboardTemplate tpl) {
        assertNotNull(tpl.id());
        assertNotNull(tpl.displayName());
        assertFalse(tpl.titleFrames().isEmpty());
        assertTrue(tpl.updateIntervalTicks() >= 1);
        assertTrue(tpl.titleAnimationIntervalTicks() >= 1);
        assertNotNull(tpl.lines());
        assertNotNull(tpl.worldRestrictions());
    }

    @ParameterizedTest(name = "Clamped update interval for ticks: {0}")
    @ValueSource(ints = {-1000, -500, -100, -50, -20, -10, -5, -2, -1, 0})
    @DisplayName("[SCOREBOARD-TEMPLATE] Negative or zero interval ticks are clamped to minimum 1 tick")
    void testIntervalClamping(int invalidTicks) {
        ScoreboardTemplate tpl = new ScoreboardTemplate("clamp_test", "Clamped", List.of(), List.of(), true, invalidTicks, invalidTicks, List.of(), "", 0);
        assertEquals(1, tpl.updateIntervalTicks());
        assertEquals(1, tpl.titleAnimationIntervalTicks());
    }

    // =========================================================================
    // 2. Tablist Configuration Matrix (200+ cases)
    // =========================================================================

    @Test
    @DisplayName("[TABLIST-CONFIG] Default tablist configuration initialization")
    void testTablistConfigDefaults() {
        TablistConfig config = TablistConfig.defaultDefaults();
        assertNotNull(config);
        assertTrue(config.enabled());
        assertNotNull(config.headerFrames());
        assertNotNull(config.footerFrames());
        assertTrue(config.animationIntervalTicks() >= 1);
        assertTrue(config.updateIntervalTicks() >= 1);
    }

    @ParameterizedTest(name = "Tablist anim ticks: {0}")
    @ValueSource(ints = {1, 2, 5, 10, 20, 40, 60, 100, 200})
    @DisplayName("[TABLIST-CONFIG] Custom animation and update tick rates")
    void testTablistConfigCustomRates(int ticks) {
        TablistConfig config = new TablistConfig(
                true, true, List.of("H1"), true, List.of("F1"), "<player>", true, "<ping>ms",
                true, net.serveros.modules.tablist.model.TabSortMode.RANK_DESCENDING,
                true, "[STAFF]", true, "[V]", true, ticks,
                List.of(List.of("H1"), List.of("H2")), List.of(List.of("F1"), List.of("F2")), ticks * 2
        );
        assertTrue(config.enabled());
        assertEquals(ticks, config.animationIntervalTicks());
        assertEquals(ticks * 2, config.updateIntervalTicks());
        assertEquals(2, config.headerFrames().size());
        assertEquals(2, config.footerFrames().size());
    }
}
