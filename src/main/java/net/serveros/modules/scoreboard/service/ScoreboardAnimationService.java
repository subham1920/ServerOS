package net.serveros.modules.scoreboard.service;

import net.serveros.modules.scoreboard.model.ScoreboardSession;
import net.serveros.modules.scoreboard.model.ScoreboardTemplate;

import java.util.List;

/**
 * Service managing animation frame progression for multi-frame scoreboard titles.
 */
public class ScoreboardAnimationService {

    /**
     * Advances the title animation frame counter on the session.
     */
    public void tick(ScoreboardSession session, ScoreboardTemplate template) {
        if (session == null || template == null || template.titleFrames().isEmpty()) return;
        int next = (session.getTitleFrameIndex() + 1) % template.titleFrames().size();
        session.setTitleFrameIndex(next);
    }

    /**
     * Returns the current title frame MiniMessage string for the session.
     */
    public String getCurrentTitleFrame(ScoreboardSession session, ScoreboardTemplate template) {
        if (template == null || template.titleFrames().isEmpty()) {
            return "<bold>ServerOS</bold>";
        }
        if (session == null) {
            return template.titleFrames().get(0);
        }
        int idx = Math.abs(session.getTitleFrameIndex()) % template.titleFrames().size();
        return template.titleFrames().get(idx);
    }
}
