package net.serveros.core.message;

import net.kyori.adventure.text.minimessage.MiniMessage;

import java.util.regex.Pattern;

/**
 * Shared MiniMessage and chat text sanitizer preventing exploit tag injection
 * while supporting legacy color translation and permission-based tag filtering.
 */
public final class MessageSanitizer {

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    // Regex matching disallowed interactive / exploit MiniMessage tags
    private static final Pattern DANGEROUS_TAGS_PATTERN = Pattern.compile(
            "<[/]?(?:click|hover|insert|insertion|keybind|translate|translatable|lang|selector|nbt|score)(?::[^>]+)?>",
            Pattern.CASE_INSENSITIVE
    );

    private MessageSanitizer() {}

    /**
     * Escapes all MiniMessage tags unconditionally.
     *
     * @param rawText Input string
     * @return Fully escaped text
     */
    public static String escapeAll(String rawText) {
        if (rawText == null || rawText.isBlank()) return "";
        return MINI_MESSAGE.escapeTags(rawText);
    }

    /**
     * Strips dangerous interactive tags (clicks, hovers, insertions, selectors, NBT)
     * while preserving safe styling tags (color, bold, gradient, etc.).
     *
     * @param rawText Input string
     * @return Sanitized text with dangerous tags stripped
     */
    public static String stripDangerousTags(String rawText) {
        if (rawText == null || rawText.isBlank()) return "";
        return DANGEROUS_TAGS_PATTERN.matcher(rawText).replaceAll("");
    }

    /**
     * Sanitizes input text with granular control over color, formatting, and interactive tags.
     *
     * @param rawText          Input string
     * @param allowColors      Allow color tags and legacy color codes
     * @param allowFormatting  Allow decoration tags (bold, italic, etc.)
     * @param allowInteractive Allow interactive tags (click, hover, insertion)
     * @return Sanitized text
     */
    public static String sanitize(String rawText, boolean allowColors, boolean allowFormatting, boolean allowInteractive) {
        if (rawText == null || rawText.isBlank()) return "";
        if (allowInteractive && allowColors && allowFormatting) {
            return rawText;
        }

        if (!allowColors && !allowFormatting && !allowInteractive) {
            return escapeAll(rawText);
        }

        String sanitized = allowInteractive ? rawText : stripDangerousTags(rawText);

        if (allowColors) {
            sanitized = translateLegacyColors(sanitized, allowFormatting);
        }

        return sanitized;
    }

    /**
     * Translates legacy color codes (&a, §a, etc.) into modern Adventure MiniMessage tags.
     *
     * @param text            Input text
     * @param allowFormatting If true, also translates formatting codes (&l, &o, &n, &m, &k)
     * @return Translated text
     */
    public static String translateLegacyColors(String text, boolean allowFormatting) {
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

    private static String mapLegacyCodeToTag(char code, boolean allowFormatting) {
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
