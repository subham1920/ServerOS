package net.serveros.modules.tablist.unit;

import net.serveros.modules.tablist.model.TabSortMode;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TabAnimationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TablistAnimationTest {

    @Test
    @DisplayName("Should cycle animation frames sequentially upon each tick")
    void testFrameProgression() {
        TabAnimationService service = new TabAnimationService();

        List<List<String>> headerFrames = List.of(
                List.of("Frame 1"),
                List.of("Frame 2"),
                List.of("Frame 3")
        );

        TablistConfig config = new TablistConfig(
                true, true, List.of(), true, List.of(),
                "<player>", false, "", true, TabSortMode.RANK_DESCENDING,
                false, "", false, "", true, 20,
                headerFrames, List.of(), 100
        );

        assertThat(service.getCurrentHeaderLines(config)).containsExactly("Frame 1");

        service.tick(config);
        assertThat(service.getCurrentHeaderLines(config)).containsExactly("Frame 2");

        service.tick(config);
        assertThat(service.getCurrentHeaderLines(config)).containsExactly("Frame 3");

        service.tick(config);
        assertThat(service.getCurrentHeaderLines(config)).containsExactly("Frame 1");
    }
}
