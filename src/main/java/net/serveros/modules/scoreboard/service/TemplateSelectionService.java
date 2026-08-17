package net.serveros.modules.scoreboard.service;

import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import net.serveros.modules.scoreboard.model.ScoreboardTemplate;
import org.bukkit.entity.Player;

import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Deterministic template selection engine evaluating permissions, world restrictions,
 * priority descending, and lexicographical ID tie-breaking.
 */
public class TemplateSelectionService {

    private static final Comparator<ScoreboardTemplate> TEMPLATE_COMPARATOR = Comparator
            .comparingInt(ScoreboardTemplate::priority).reversed()
            .thenComparing(ScoreboardTemplate::id);

    /**
     * Resolves the highest-priority matching template for the given player.
     *
     * @param player Target player
     * @param config Active scoreboard configuration
     * @return Deterministically resolved ScoreboardTemplate
     */
    public ScoreboardTemplate selectTemplate(Player player, ScoreboardConfig config) {
        Objects.requireNonNull(config, "config cannot be null");
        if (player == null || !player.isOnline()) {
            return config.templates().getOrDefault(config.defaultTemplateId(), ScoreboardConfig.defaultTemplate());
        }

        String worldName = (player.getWorld() != null) ? player.getWorld().getName() : "";

        List<ScoreboardTemplate> matching = config.templates().values().stream()
                // 1. Ignore disabled templates
                .filter(ScoreboardTemplate::enabled)
                // 2. Ignore templates failing required permission
                .filter(tpl -> tpl.requiredPermission().isBlank() || player.hasPermission(tpl.requiredPermission()))
                // 3. Ignore templates failing world restrictions
                .filter(tpl -> tpl.worldRestrictions().isEmpty() || tpl.worldRestrictions().contains(worldName))
                // 4. Sort by priority descending, then tie-break alphabetically by template ID
                .sorted(TEMPLATE_COMPARATOR)
                .toList();

        if (!matching.isEmpty()) {
            return matching.get(0);
        }

        // 6. Fallback to default template
        ScoreboardTemplate def = config.templates().get(config.defaultTemplateId());
        return def != null ? def : ScoreboardConfig.defaultTemplate();
    }
}
