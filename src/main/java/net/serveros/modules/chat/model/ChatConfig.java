package net.serveros.modules.chat.model;

import net.serveros.core.config.ConfigFile;
import org.bukkit.configuration.ConfigurationSection;

import java.util.*;

/**
 * Immutable configuration snapshot for the Chat module.
 */
public record ChatConfig(
        boolean enabled,
        String defaultFormat,
        Map<String, String> rankFormats,
        boolean hoverEnabled,
        List<String> hoverLines,
        String clickSuggestCommand,
        boolean mentionsEnabled,
        String mentionHighlightFormat,
        boolean mentionSoundEnabled,
        String mentionSoundName,
        float mentionSoundVolume,
        float mentionSoundPitch,
        boolean mentionActionBarEnabled,
        String mentionActionBarText,
        boolean antiSpamEnabled,
        long antiSpamMinIntervalMs,
        boolean antiSpamBlockRepeated,
        int antiSpamRepeatedWindowSeconds,
        boolean capsEnabled,
        int capsMinLength,
        int capsThresholdPercent,
        ChatCapsAction capsAction,
        int messageMaxLength,
        boolean localChatEnabled,
        double localChatRadius,
        String localChatFormat,
        boolean ignoreEnabled
) {
    public ChatConfig {
        defaultFormat = (defaultFormat != null && !defaultFormat.isBlank()) ? defaultFormat : "<rank_prefix><display_name><gray>: <white><message>";
        rankFormats = (rankFormats != null) ? Map.copyOf(rankFormats) : Map.of();
        hoverLines = (hoverLines != null) ? List.copyOf(hoverLines) : List.of();
        clickSuggestCommand = (clickSuggestCommand != null) ? clickSuggestCommand : "/msg <player> ";
        mentionHighlightFormat = (mentionHighlightFormat != null && !mentionHighlightFormat.isBlank()) ? mentionHighlightFormat : "<yellow>@<player></yellow>";
        mentionSoundName = (mentionSoundName != null && !mentionSoundName.isBlank()) ? mentionSoundName : "BLOCK_NOTE_BLOCK_BELL";
        mentionActionBarText = (mentionActionBarText != null && !mentionActionBarText.isBlank()) ? mentionActionBarText : "<yellow><sender> mentioned you in chat!</yellow>";
        capsAction = (capsAction != null) ? capsAction : ChatCapsAction.BLOCK;
        messageMaxLength = Math.max(1, messageMaxLength);
        localChatRadius = Math.max(1.0, localChatRadius);
        localChatFormat = (localChatFormat != null && !localChatFormat.isBlank()) ? localChatFormat : "<dark_gray>[<yellow>L</yellow>]</dark_gray> <rank_prefix><display_name><gray>: <white><message>";
    }

    public static ChatConfig loadFrom(ConfigFile config) {
        if (config == null) {
            return defaultDefaults();
        }

        boolean enabled = config.getBoolean("chat.enabled", true);
        String defaultFormat = config.getString("chat.format.default", "<rank_prefix><display_name><gray>: <white><message>");

        Map<String, String> rankFormats = new LinkedHashMap<>();
        ConfigurationSection rankSec = (config.get() != null) ? config.get().getConfigurationSection("chat.format.ranks") : null;
        if (rankSec != null) {
            for (String key : rankSec.getKeys(false)) {
                rankFormats.put(key, rankSec.getString(key));
            }
        }

        boolean hoverEnabled = config.getBoolean("chat.hover.enabled", true);
        List<String> hoverLines = config.getStringList("chat.hover.lines");
        if (hoverLines.isEmpty()) {
            hoverLines = List.of(
                    "<gold><bold><player></bold></gold>",
                    "<gray>Rank: <white><rank></white>",
                    "<gray>World: <white><world></white>",
                    "<gray>Ping: <yellow><ping>ms</yellow>",
                    "",
                    "<dark_gray>Click to message</dark_gray>"
            );
        }

        String clickSuggest = config.getString("chat.click.suggest-command", "/msg <player> ");

        boolean mentionsEnabled = config.getBoolean("chat.mentions.enabled", true);
        String mentionFormat = config.getString("chat.mentions.highlight-format", "<yellow>@<player></yellow>");
        boolean mentionSoundEnabled = config.getBoolean("chat.mentions.sound.enabled", true);
        String soundName = config.getString("chat.mentions.sound.name", "BLOCK_NOTE_BLOCK_BELL");
        float soundVolume = (float) config.getDouble("chat.mentions.sound.volume", 1.0);
        float soundPitch = (float) config.getDouble("chat.mentions.sound.pitch", 1.5);
        boolean actionbarEnabled = config.getBoolean("chat.mentions.action-bar.enabled", true);
        String actionbarText = config.getString("chat.mentions.action-bar.text", "<yellow><sender> mentioned you in chat!</yellow>");

        boolean antiSpam = config.getBoolean("chat.anti-spam.enabled", true);
        long minInterval = (config.get() != null) ? config.get().getLong("chat.anti-spam.minimum-interval-ms", 1000L) : 1000L;
        boolean blockRepeated = config.getBoolean("chat.anti-spam.block-repeated", true);
        int repeatedWindow = config.getInt("chat.anti-spam.repeated-time-window-seconds", 10);

        boolean capsEnabled = config.getBoolean("chat.anti-spam.caps.enabled", true);
        int capsMinLength = config.getInt("chat.anti-spam.caps.minimum-length", 6);
        int capsThreshold = config.getInt("chat.anti-spam.caps.threshold-percent", 70);
        String capsActionStr = config.getString("chat.anti-spam.caps.action", "BLOCK");
        ChatCapsAction capsAction = ChatCapsAction.fromString(capsActionStr, ChatCapsAction.BLOCK);

        int maxLen = config.getInt("chat.message.max-length", 256);

        boolean localEnabled = config.getBoolean("chat.local.enabled", false);
        double localRadius = config.getDouble("chat.local.radius", 100.0);
        String localFormat = config.getString("chat.local.format", "<dark_gray>[<yellow>L</yellow>]</dark_gray> <rank_prefix><display_name><gray>: <white><message>");

        boolean ignoreEnabled = config.getBoolean("chat.ignore.enabled", true);

        return new ChatConfig(
                enabled,
                defaultFormat,
                rankFormats,
                hoverEnabled,
                hoverLines,
                clickSuggest,
                mentionsEnabled,
                mentionFormat,
                mentionSoundEnabled,
                soundName,
                soundVolume,
                soundPitch,
                actionbarEnabled,
                actionbarText,
                antiSpam,
                minInterval,
                blockRepeated,
                repeatedWindow,
                capsEnabled,
                capsMinLength,
                capsThreshold,
                capsAction,
                maxLen,
                localEnabled,
                localRadius,
                localFormat,
                ignoreEnabled
        );
    }

    public static ChatConfig defaultDefaults() {
        return new ChatConfig(
                true,
                "<rank_prefix><display_name><gray>: <white><message>",
                Map.of(),
                true,
                List.of(
                        "<gold><bold><player></bold></gold>",
                        "<gray>Rank: <white><rank></white>",
                        "<gray>World: <white><world></white>",
                        "<gray>Ping: <yellow><ping>ms</yellow>",
                        "",
                        "<dark_gray>Click to message</dark_gray>"
                ),
                "/msg <player> ",
                true,
                "<yellow>@<player></yellow>",
                true,
                "BLOCK_NOTE_BLOCK_BELL",
                1.0f,
                1.5f,
                true,
                "<yellow><sender> mentioned you in chat!</yellow>",
                true,
                1000L,
                true,
                10,
                true,
                6,
                70,
                ChatCapsAction.BLOCK,
                256,
                false,
                100.0,
                "<dark_gray>[<yellow>L</yellow>]</dark_gray> <rank_prefix><display_name><gray>: <white><message>",
                true
        );
    }
}
