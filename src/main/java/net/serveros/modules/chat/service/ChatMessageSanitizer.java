package net.serveros.modules.chat.service;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.entity.Player;

import java.util.regex.Pattern;

/**
 * Sanitizes player chat input, strictly preventing unauthorized tag injection (clicks, hovers, insertions)
 * while respecting permissions for colors and formatting.
 */
public class ChatMessageSanitizer {

    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    // Regex matching disallowed interactive MiniMessage tags
    private static final Pattern DANGEROUS_TAGS_PATTERN = Pattern.compile(
            "<[/]?(?:click|hover|insertion|keybind|translatable|selector|nbt|score)(?::[^>]+)?>",
            Pattern.CASE_INSENSITIVE
    );

    // Regex matching legacy color codes (&a, &1, §a, etc.)
    private static final Pattern LEGACY_COLOR_PATTERN = Pattern.compile("&([0-9a-fk-orA-FK-OR])");

    /**
     * Sanitizes raw chat text based on player permissions.
     */
    public String sanitize(Player player, String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        if (player == null) {
            return miniMessage.escapeTags(rawText);
        }

        // 1. Full Admin Format Permission
        if (player.hasPermission("serveros.chat.format.all")) {
            return rawText;
        }

        boolean hasColor = player.hasPermission("serveros.chat.color");
        boolean hasFormat = player.hasPermission("serveros.chat.format");

        // 2. Neither Color nor Format -> Escape all tags completely
        if (!hasColor && !hasFormat) {
            return miniMessage.escapeTags(rawText);
        }

        // 3. Has Color or Format -> Strip dangerous interactive tags and translate legacy codes if color enabled
        String sanitized = DANGEROUS_TAGS_PATTERN.matcher(rawText).replaceAll("");

        if (hasColor) {
            sanitized = translateLegacyColors(sanitized, hasFormat);
        }

        return sanitized;
    }

    private String translateLegacyColors(String text, boolean allowFormatting) {
        if (text == null) return "";
        StringBuilder sb = new StringBuilder();
        int len = text.length();
        for (int i = 0; i < len; i++) {
            char c = text.charAt(i);
            if ((c == '&' || c == '§') && i + 1 < len) {
                char code = Character.toLowerCase(text.charAt(i + 1));
                String tag = mapLegacyCodeToTag(code, allowFormatting);
                if (tag != null) {
                    sb.append(tag);
                    i++; // skip code char
                    continue;
                }
            }
            sb.append(c);
        }
        return sb.toString();
    }

    private String mapLegacyCodeToTag(char code, boolean allowFormatting) {
        return switch (code) {
            case '0' -> "<black>";
            case '1' -> "<dark_blue>";
            case '2' -> "<dark_green>";
            case '3' -> "<dark_aqua>";
            case '4' -> "<dark_red>";
            case '5' -> "<dark_purple>";
            case '6' -> "<gold>";
            case '7' -> "<gray>";
            case '8' -> "<dark_gray>";
            case '9' -> "<blue>";
            case 'a' -> "<green>";
            case 'b' -> "<aqua>";
            case 'c' -> "<red>";
            case 'd' -> "<light_purple>";
            case 'e' -> "<yellow>";
            case 'f' -> "<white>";
            case 'k' -> allowFormatting ? "<obfuscated>" : null;
            case 'l' -> allowFormatting ? "<bold>" : null;
            case 'm' -> allowFormatting ? "<strikethrough>" : null;
            case 'n' -> allowFormatting ? "<underlined>" : null;
            case 'o' -> allowFormatting ? "<italic>" : null;
            case 'r' -> "<reset>";
            default -> null;
        };
    }
}
