package net.serveros.modules.scoreboard.model;

import net.serveros.core.config.ConfigFile;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * Immutable configuration snapshot for the Scoreboard module.
 */
public record ScoreboardConfig(
        boolean enabled,
        ScoreboardOwnershipMode ownershipMode,
        boolean restorePrevious,
        ScoreboardTakeoverPolicy takeoverPolicy,
        String defaultTemplateId,
        int dynamicUpdateIntervalTicks,
        int pingUpdateIntervalTicks,
        int balanceUpdateIntervalTicks,
        int animationIntervalTicks,
        Map<String, ScoreboardTemplate> templates
) {
    public ScoreboardConfig {
        ownershipMode = ownershipMode != null ? ownershipMode : ScoreboardOwnershipMode.SERVEROS;
        takeoverPolicy = takeoverPolicy != null ? takeoverPolicy : ScoreboardTakeoverPolicy.YIELD;
        defaultTemplateId = (defaultTemplateId != null && !defaultTemplateId.isBlank()) ? defaultTemplateId : "default";
        dynamicUpdateIntervalTicks = Math.max(1, dynamicUpdateIntervalTicks);
        pingUpdateIntervalTicks = Math.max(1, pingUpdateIntervalTicks);
        balanceUpdateIntervalTicks = Math.max(1, balanceUpdateIntervalTicks);
        animationIntervalTicks = Math.max(1, animationIntervalTicks);
        templates = templates != null ? Map.copyOf(templates) : Map.of();
    }

    public static ScoreboardConfig loadFrom(ConfigFile config) {
        if (config == null) {
            return defaultDefaults();
        }

        boolean enabled = config.getBoolean("scoreboard.enabled", true);
        String ownershipModeStr = config.getString("scoreboard.ownership.mode", "serveros");
        ScoreboardOwnershipMode ownershipMode = ScoreboardOwnershipMode.fromString(ownershipModeStr, ScoreboardOwnershipMode.SERVEROS);

        boolean restorePrevious = config.getBoolean("scoreboard.ownership.restore-previous", true);
        String takeoverPolicyStr = config.getString("scoreboard.ownership.takeover-policy", "YIELD");
        ScoreboardTakeoverPolicy takeoverPolicy = ScoreboardTakeoverPolicy.fromString(takeoverPolicyStr, ScoreboardTakeoverPolicy.YIELD);

        String defaultTemplateId = config.getString("scoreboard.default-template", "default");

        int dynamicTicks = config.getInt("scoreboard.refresh.dynamic-ticks", 20);
        int pingTicks = config.getInt("scoreboard.refresh.ping-and-counts-ticks", 100);
        int balanceTicks = config.getInt("scoreboard.refresh.balance-ticks", 200);
        int animationTicks = config.getInt("scoreboard.refresh.animation-ticks", 10);

        Map<String, ScoreboardTemplate> templates = new LinkedHashMap<>();
        ConfigurationSection templatesSection = (config.get() != null) ? config.get().getConfigurationSection("scoreboard.templates") : null;

        if (templatesSection != null) {
            for (String key : templatesSection.getKeys(false)) {
                ConfigurationSection sec = templatesSection.getConfigurationSection(key);
                if (sec == null) continue;

                String displayName = sec.getString("display-name", key);
                List<String> titleFrames = sec.getStringList("title");
                if (titleFrames.isEmpty()) {
                    String singleTitle = sec.getString("title");
                    if (singleTitle != null && !singleTitle.isBlank()) {
                        titleFrames = List.of(singleTitle);
                    } else {
                        titleFrames = List.of("<bold>ServerOS</bold>");
                    }
                }
                List<String> lines = sec.getStringList("lines");
                boolean tplEnabled = sec.getBoolean("enabled", true);
                int updateInterval = sec.getInt("update-interval-ticks", 20);
                int animInterval = sec.getInt("title-animation-interval-ticks", 10);
                List<String> worlds = sec.getStringList("world-restrictions");
                String requiredPerm = sec.getString("required-permission", "");
                int priority = sec.getInt("priority", 0);

                templates.put(key, new ScoreboardTemplate(
                        key,
                        displayName,
                        titleFrames,
                        lines,
                        tplEnabled,
                        updateInterval,
                        animInterval,
                        worlds,
                        requiredPerm,
                        priority
                ));
            }
        }

        if (templates.isEmpty()) {
            templates.put("default", defaultTemplate());
        }

        return new ScoreboardConfig(
                enabled,
                ownershipMode,
                restorePrevious,
                takeoverPolicy,
                defaultTemplateId,
                dynamicTicks,
                pingTicks,
                balanceTicks,
                animationTicks,
                templates
        );
    }

    public static ScoreboardTemplate defaultTemplate() {
        return new ScoreboardTemplate(
                "default",
                "Default Survival",
                List.of("<gradient:#00c6ff:#0072ff><bold>ServerOS Network</bold></gradient>"),
                List.of(
                        "<gray>Player: <white><player>",
                        "<gray>Rank: <rank_prefix><rank>",
                        "<gray>Balance: <gold>$<balance></gold>",
                        "",
                        "<gray>World: <white><world>",
                        "<gray>Coords: <white><x>, <y>, <z>",
                        "",
                        "<gray>Online: <green><visible_players></green><dark_gray>/</dark_gray><white><max_players></white>",
                        "<gray>Ping: <yellow><ping>ms</yellow> <dark_gray>•</dark_gray> TPS: <green><server_tps></green>",
                        "",
                        "<dark_gray>play.yourserver.net</dark_gray>"
                ),
                true,
                20,
                10,
                List.of(),
                "",
                0
        );
    }

    public static ScoreboardConfig defaultDefaults() {
        return new ScoreboardConfig(
                true,
                ScoreboardOwnershipMode.SERVEROS,
                true,
                ScoreboardTakeoverPolicy.YIELD,
                "default",
                20,
                100,
                200,
                10,
                Map.of("default", defaultTemplate())
        );
    }
}
