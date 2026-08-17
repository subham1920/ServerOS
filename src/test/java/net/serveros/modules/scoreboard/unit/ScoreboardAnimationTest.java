package net.serveros.modules.scoreboard.unit;

import net.serveros.modules.scoreboard.model.ScoreboardOwnershipState;
import net.serveros.modules.scoreboard.model.ScoreboardSession;
import net.serveros.modules.scoreboard.model.ScoreboardTemplate;
import net.serveros.modules.scoreboard.service.ScoreboardAnimationService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ScoreboardAnimationTest {

    @Test
    @DisplayName("Should advance animated title frames sequentially")
    void testTitleFrameProgression() {
        ScoreboardAnimationService service = new ScoreboardAnimationService();
        List<String> frames = List.of("Frame 1", "Frame 2", "Frame 3");
        ScoreboardTemplate template = new ScoreboardTemplate("anim", "Anim", frames, List.of(), true, 20, 10, List.of(), "", 0);

        ScoreboardSession session = new ScoreboardSession(UUID.randomUUID(), 1L, null, null, null, ScoreboardOwnershipState.ACTIVE, "anim");

        assertThat(service.getCurrentTitleFrame(session, template)).isEqualTo("Frame 1");

        service.tick(session, template);
        assertThat(service.getCurrentTitleFrame(session, template)).isEqualTo("Frame 2");

        service.tick(session, template);
        assertThat(service.getCurrentTitleFrame(session, template)).isEqualTo("Frame 3");

        service.tick(session, template);
        assertThat(service.getCurrentTitleFrame(session, template)).isEqualTo("Frame 1");
    }
}
