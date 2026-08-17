package net.serveros.modules.utilities.model;

import java.util.Map;

/**
 * Immutable snapshot of heavily computed world metrics (chunks, entity counts).
 */
public record ExpensiveDiagnosticsSnapshot(
        long timestamp,
        int totalLoadedChunks,
        int totalEntities,
        Map<String, Integer> perWorldChunks,
        Map<String, Integer> perWorldEntities
) {
}
