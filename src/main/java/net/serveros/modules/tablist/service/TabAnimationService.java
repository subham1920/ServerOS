package net.serveros.modules.tablist.service;

import net.serveros.modules.tablist.model.TablistConfig;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Service managing animation frame progression for multi-frame tablist headers and footers.
 */
public class TabAnimationService {

    private final AtomicInteger headerFrameIndex = new AtomicInteger(0);
    private final AtomicInteger footerFrameIndex = new AtomicInteger(0);

    /**
     * Advances the animation frame counters.
     */
    public void tick(TablistConfig config) {
        if (!config.animationEnabled()) return;

        if (!config.headerFrames().isEmpty()) {
            headerFrameIndex.updateAndGet(i -> (i + 1) % config.headerFrames().size());
        }
        if (!config.footerFrames().isEmpty()) {
            footerFrameIndex.updateAndGet(i -> (i + 1) % config.footerFrames().size());
        }
    }

    /**
     * Resolves the current lines to render for the header.
     */
    public List<String> getCurrentHeaderLines(TablistConfig config) {
        if (config.animationEnabled() && !config.headerFrames().isEmpty()) {
            int idx = Math.abs(headerFrameIndex.get()) % config.headerFrames().size();
            return config.headerFrames().get(idx);
        }
        return config.headerLines();
    }

    /**
     * Resolves the current lines to render for the footer.
     */
    public List<String> getCurrentFooterLines(TablistConfig config) {
        if (config.animationEnabled() && !config.footerFrames().isEmpty()) {
            int idx = Math.abs(footerFrameIndex.get()) % config.footerFrames().size();
            return config.footerFrames().get(idx);
        }
        return config.footerLines();
    }

    public void reset() {
        headerFrameIndex.set(0);
        footerFrameIndex.set(0);
    }
}
