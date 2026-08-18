package net.serveros.modules.chat.service;

import net.serveros.core.message.MessageSanitizer;
import org.bukkit.entity.Player;

/**
 * Sanitizes player chat input, strictly preventing unauthorized tag injection (clicks, hovers, insertions)
 * while respecting permissions for colors and formatting. Delegates to {@link MessageSanitizer}.
 */
public class ChatMessageSanitizer {

    /**
     * Sanitizes raw chat text based on player permissions.
     *
     * @param player  Player author
     * @param rawText Raw text entered in chat
     * @return Sanitized string
     */
    public String sanitize(Player player, String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }
        if (player == null) {
            return MessageSanitizer.escapeAll(rawText);
        }

        boolean hasAll = player.hasPermission("serveros.chat.format.all");
        boolean hasColor = player.hasPermission("serveros.chat.color");
        boolean hasFormat = player.hasPermission("serveros.chat.format");

        return MessageSanitizer.sanitize(rawText, hasColor, hasFormat, hasAll);
    }
}
