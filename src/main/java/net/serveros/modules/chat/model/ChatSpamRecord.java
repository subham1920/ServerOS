package net.serveros.modules.chat.model;

/**
 * Thread-safe record tracking rate-limiting timestamps and last message hash for anti-spam.
 */
public record ChatSpamRecord(
        long lastMessageTimestamp,
        String lastMessageText
) {
    public static ChatSpamRecord empty() {
        return new ChatSpamRecord(0, "");
    }
}
