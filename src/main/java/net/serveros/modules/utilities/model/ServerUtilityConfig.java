package net.serveros.modules.utilities.model;

import net.serveros.core.config.ConfigFile;

import java.util.List;

/**
 * Immutable configuration holder for the Server Utilities module.
 */
public record ServerUtilityConfig(
        boolean enabled,
        int defaultWeatherDurationSeconds,
        boolean notifyWorldOnChange,
        String broadcastPrefix,
        String broadcastSound,
        boolean broadcastPlaySound,
        String maintenanceKickMessage,
        String maintenanceDefaultReason,
        boolean maintenancePersistAcrossRestart,
        int defaultRestartDelaySeconds,
        List<Integer> countdownBroadcastIntervals,
        String restartBroadcastPrefix,
        String restartSound,
        int cheapDiagnosticsCacheSeconds,
        int expensiveDiagnosticsCacheSeconds,
        String hubTitle,
        String soundClick,
        String soundToggle,
        String soundDanger,
        String soundBack
) {

    public static ServerUtilityConfig defaults() {
        return new ServerUtilityConfig(
                true,
                600,
                true,
                "<dark_gray>[<gradient:#ff512f:#dd2476><bold>ANNOUNCEMENT</bold></gradient>]</dark_gray> ",
                "BLOCK_NOTE_BLOCK_CHIME",
                true,
                "<red><bold>Server Maintenance</bold></red>\n\n<gray>The server is currently undergoing scheduled maintenance.\nPlease check back later!</gray>\n\n<dark_gray>Reason: <white><reason></white></dark_gray>",
                "Scheduled system upgrades",
                true,
                60,
                List.of(300, 180, 120, 60, 30, 15, 10, 5, 4, 3, 2, 1),
                "<dark_gray>[<gradient:#ff416c:#ff4b2b><bold>RESTART</bold></gradient>]</dark_gray> ",
                "BLOCK_NOTE_BLOCK_PLING",
                5,
                60,
                "<gradient:#00c6ff:#0072ff><bold>Server Utilities</bold></gradient>",
                "UI_BUTTON_CLICK",
                "BLOCK_NOTE_BLOCK_PLING",
                "ENTITY_ENDERMAN_TELEPORT",
                "ITEM_ARMOR_EQUIP_GENERIC"
        );
    }

    public static ServerUtilityConfig loadFrom(ConfigFile config) {
        if (config == null) {
            return defaults();
        }

        boolean enabled = config.getBoolean("server-utilities.enabled", true);
        int defaultWeatherDuration = config.getInt("server-utilities.environment.default-weather-duration-seconds", 600);
        boolean notifyWorld = config.getBoolean("server-utilities.environment.notify-world-on-change", true);

        String bcastPrefix = config.getString("server-utilities.broadcast.prefix", "<dark_gray>[<gradient:#ff512f:#dd2476><bold>ANNOUNCEMENT</bold></gradient>]</dark_gray> ");
        String bcastSound = config.getString("server-utilities.broadcast.sound", "BLOCK_NOTE_BLOCK_CHIME");
        boolean bcastPlaySound = config.getBoolean("server-utilities.broadcast.play-sound", true);

        String maintKickMsg = config.getString("server-utilities.maintenance.kick-message", "<red><bold>Server Maintenance</bold></red>\n\n<gray>The server is currently undergoing scheduled maintenance.\nPlease check back later!</gray>\n\n<dark_gray>Reason: <white><reason></white></dark_gray>");
        String maintDefaultReason = config.getString("server-utilities.maintenance.default-reason", "Scheduled system upgrades");
        boolean maintPersist = config.getBoolean("server-utilities.maintenance.persist-across-restart", true);

        int defRestartDelay = config.getInt("server-utilities.lifecycle.default-restart-delay-seconds", 60);
        List<String> rawIntervals = config.getStringList("server-utilities.lifecycle.countdown-broadcast-intervals");
        List<Integer> intervals = new java.util.ArrayList<>();
        if (rawIntervals != null && !rawIntervals.isEmpty()) {
            for (String s : rawIntervals) {
                try {
                    intervals.add(Integer.parseInt(s.trim()));
                } catch (NumberFormatException ignored) {}
            }
        }
        if (intervals.isEmpty()) {
            intervals = List.of(300, 180, 120, 60, 30, 15, 10, 5, 4, 3, 2, 1);
        }
        String restartPrefix = config.getString("server-utilities.lifecycle.broadcast-prefix", "<dark_gray>[<gradient:#ff416c:#ff4b2b><bold>RESTART</bold></gradient>]</dark_gray> ");
        String restartSound = config.getString("server-utilities.lifecycle.sound", "BLOCK_NOTE_BLOCK_PLING");

        int cheapCache = config.getInt("server-utilities.diagnostics.cheap-cache-seconds", 5);
        int expCache = config.getInt("server-utilities.diagnostics.expensive-cache-seconds", 60);

        String hubTitle = config.getString("server-utilities.gui.hub-title", "<gradient:#00c6ff:#0072ff><bold>Server Utilities</bold></gradient>");
        String soundClick = config.getString("server-utilities.gui.sounds.click", "UI_BUTTON_CLICK");
        String soundToggle = config.getString("server-utilities.gui.sounds.toggle", "BLOCK_NOTE_BLOCK_PLING");
        String soundDanger = config.getString("server-utilities.gui.sounds.danger", "ENTITY_ENDERMAN_TELEPORT");
        String soundBack = config.getString("server-utilities.gui.sounds.back", "ITEM_ARMOR_EQUIP_GENERIC");

        return new ServerUtilityConfig(
                enabled,
                defaultWeatherDuration,
                notifyWorld,
                bcastPrefix,
                bcastSound,
                bcastPlaySound,
                maintKickMsg,
                maintDefaultReason,
                maintPersist,
                defRestartDelay,
                intervals,
                restartPrefix,
                restartSound,
                cheapCache,
                expCache,
                hubTitle,
                soundClick,
                soundToggle,
                soundDanger,
                soundBack
        );
    }
}
