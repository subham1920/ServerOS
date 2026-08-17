package net.serveros.modules.tablist.model;

import net.serveros.core.config.ConfigFile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Immutable configuration snapshot for the Tablist module.
 */
public record TablistConfig(
        boolean enabled,
        boolean headerEnabled,
        List<String> headerLines,
        boolean footerEnabled,
        List<String> footerLines,
        String nameFormat,
        boolean showPing,
        String pingFormat,
        boolean sortingEnabled,
        TabSortMode sortMode,
        boolean staffIndicatorEnabled,
        String staffIndicatorText,
        boolean vanishedIndicatorEnabled,
        String vanishedIndicatorText,
        boolean animationEnabled,
        int animationIntervalTicks,
        List<List<String>> headerFrames,
        List<List<String>> footerFrames,
        int updateIntervalTicks
) {
    public TablistConfig {
        headerLines = headerLines != null ? List.copyOf(headerLines) : List.of();
        footerLines = footerLines != null ? List.copyOf(footerLines) : List.of();
        nameFormat = nameFormat != null ? nameFormat : "<rank_prefix><display_name><rank_suffix>";
        pingFormat = pingFormat != null ? pingFormat : " <dark_gray>(<yellow><ping>ms</yellow><dark_gray>)</dark_gray>";
        sortMode = sortMode != null ? sortMode : TabSortMode.RANK_DESCENDING;
        staffIndicatorText = staffIndicatorText != null ? staffIndicatorText : "<red>[STAFF]</red> ";
        vanishedIndicatorText = vanishedIndicatorText != null ? vanishedIndicatorText : "<gray>[V]</gray> ";
        headerFrames = headerFrames != null ? List.copyOf(headerFrames) : List.of();
        footerFrames = footerFrames != null ? List.copyOf(footerFrames) : List.of();
        animationIntervalTicks = Math.max(1, animationIntervalTicks);
        updateIntervalTicks = Math.max(1, updateIntervalTicks);
    }

    public static TablistConfig loadFrom(ConfigFile config) {
        if (config == null) {
            return defaultDefaults();
        }

        boolean enabled = config.getBoolean("tablist.enabled", true);
        boolean headerEnabled = config.getBoolean("tablist.header.enabled", true);
        List<String> headerLines = config.getStringList("tablist.header.lines");
        if (headerLines == null || headerLines.isEmpty()) {
            headerLines = List.of(
                    "<gradient:#00c6ff:#0072ff><bold>ServerOS Network</bold></gradient>",
                    "<gray>Welcome back, <yellow><player></yellow>!</gray>",
                    ""
            );
        }

        boolean footerEnabled = config.getBoolean("tablist.footer.enabled", true);
        List<String> footerLines = config.getStringList("tablist.footer.lines");
        if (footerLines == null || footerLines.isEmpty()) {
            footerLines = List.of(
                    "",
                    "<gray>Online: <green><visible_players></green><dark_gray>/</dark_gray><white><max_players></white> <dark_gray>•</dark_gray> Ping: <yellow><ping>ms</yellow> <dark_gray>•</dark_gray> TPS: <green><server_tps></green></gray>",
                    "<dark_gray>play.yourserver.net</dark_gray>"
            );
        }

        String nameFormat = config.getString("tablist.player-list.name-format", "<rank_prefix><display_name><rank_suffix>");
        boolean showPing = config.getBoolean("tablist.player-list.show-ping", false);
        String pingFormat = config.getString("tablist.player-list.ping-format", " <dark_gray>(<yellow><ping>ms</yellow><dark_gray>)</dark_gray>");
        boolean sortingEnabled = config.getBoolean("tablist.player-list.sorting.enabled", true);
        String sortModeStr = config.getString("tablist.player-list.sorting.mode", "RANK_DESCENDING");
        TabSortMode sortMode = TabSortMode.fromString(sortModeStr, TabSortMode.RANK_DESCENDING);

        boolean staffIndicatorEnabled = config.getBoolean("tablist.staff.indicator.enabled", true);
        String staffIndicatorText = config.getString("tablist.staff.indicator.text", "<red>[STAFF]</red> ");

        boolean vanishedIndicatorEnabled = config.getBoolean("tablist.vanished.indicator.enabled", true);
        String vanishedIndicatorText = config.getString("tablist.vanished.indicator.text", "<gray>[V]</gray> ");

        boolean animationEnabled = config.getBoolean("tablist.animation.enabled", false);
        int animationIntervalTicks = config.getInt("tablist.animation.interval-ticks", 20);

        List<List<String>> headerFrames = new ArrayList<>();
        List<List<String>> footerFrames = new ArrayList<>();

        int updateIntervalTicks = config.getInt("tablist.update-intervals.ping-and-counts-ticks", 100);

        return new TablistConfig(
                enabled,
                headerEnabled,
                headerLines,
                footerEnabled,
                footerLines,
                nameFormat,
                showPing,
                pingFormat,
                sortingEnabled,
                sortMode,
                staffIndicatorEnabled,
                staffIndicatorText,
                vanishedIndicatorEnabled,
                vanishedIndicatorText,
                animationEnabled,
                animationIntervalTicks,
                headerFrames,
                footerFrames,
                updateIntervalTicks
        );
    }

    public static TablistConfig defaultDefaults() {
        return new TablistConfig(
                true,
                true,
                List.of(
                        "<gradient:#00c6ff:#0072ff><bold>ServerOS Network</bold></gradient>",
                        "<gray>Welcome back, <yellow><player></yellow>!</gray>",
                        ""
                ),
                true,
                List.of(
                        "",
                        "<gray>Online: <green><visible_players></green><dark_gray>/</dark_gray><white><max_players></white> <dark_gray>•</dark_gray> Ping: <yellow><ping>ms</yellow> <dark_gray>•</dark_gray> TPS: <green><server_tps></green></gray>",
                        "<dark_gray>play.yourserver.net</dark_gray>"
                ),
                "<rank_prefix><display_name><rank_suffix>",
                false,
                " <dark_gray>(<yellow><ping>ms</yellow><dark_gray>)</dark_gray>",
                true,
                TabSortMode.RANK_DESCENDING,
                true,
                "<red>[STAFF]</red> ",
                true,
                "<gray>[V]</gray> ",
                false,
                20,
                Collections.emptyList(),
                Collections.emptyList(),
                100
        );
    }
}
