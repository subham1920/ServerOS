package net.serveros.modules.chat.service;

import net.serveros.modules.chat.model.ChatCapsAction;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.model.ChatSpamRecord;
import org.bukkit.entity.Player;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe anti-spam service handling rate-limiting cooldowns, repeated message blocking,
 * message length limits, and configurable caps policy (BLOCK, WARN, ALLOW).
 */
public class ChatAntiSpamService {

    private final ConcurrentHashMap<UUID, ChatSpamRecord> spamRecords = new ConcurrentHashMap<>();

    public enum SpamCheckResult {
        PASSED,
        BLOCKED_COOLDOWN,
        BLOCKED_REPEATED,
        BLOCKED_CAPS,
        BLOCKED_TOO_LONG,
        WARNED_CAPS
    }

    /**
     * Evaluates a player's chat message against active anti-spam policies.
     */
    public SpamCheckResult checkMessage(Player player, String rawMessage, ChatConfig config) {
        if (player == null || rawMessage == null) return SpamCheckResult.PASSED;

        if (player.hasPermission("serveros.chat.spam.bypass") || !config.antiSpamEnabled()) {
            return SpamCheckResult.PASSED;
        }

        // 1. Max Length Check
        if (rawMessage.length() > config.messageMaxLength()) {
            return SpamCheckResult.BLOCKED_TOO_LONG;
        }

        long now = System.currentTimeMillis();
        UUID uuid = player.getUniqueId();
        ChatSpamRecord record = spamRecords.getOrDefault(uuid, ChatSpamRecord.empty());

        // 2. Cooldown Rate-Limit Check
        long elapsed = now - record.lastMessageTimestamp();
        if (elapsed < config.antiSpamMinIntervalMs()) {
            return SpamCheckResult.BLOCKED_COOLDOWN;
        }

        // 3. Repeated Message Check
        if (config.antiSpamBlockRepeated() && elapsed < (config.antiSpamRepeatedWindowSeconds() * 1000L)) {
            if (rawMessage.trim().equalsIgnoreCase(record.lastMessageText().trim())) {
                return SpamCheckResult.BLOCKED_REPEATED;
            }
        }

        // 4. Caps Check
        SpamCheckResult capsResult = checkCaps(rawMessage, config);
        if (capsResult != SpamCheckResult.PASSED && capsResult != SpamCheckResult.WARNED_CAPS) {
            return capsResult;
        }

        // Record valid message
        spamRecords.put(uuid, new ChatSpamRecord(now, rawMessage));
        return capsResult;
    }

    private SpamCheckResult checkCaps(String message, ChatConfig config) {
        if (!config.capsEnabled() || config.capsAction() == ChatCapsAction.ALLOW) {
            return SpamCheckResult.PASSED;
        }

        if (message.length() < config.capsMinLength()) {
            return SpamCheckResult.PASSED;
        }

        int upperCount = 0;
        int letterCount = 0;
        for (char c : message.toCharArray()) {
            if (Character.isLetter(c)) {
                letterCount++;
                if (Character.isUpperCase(c)) {
                    upperCount++;
                }
            }
        }

        if (letterCount < config.capsMinLength()) {
            return SpamCheckResult.PASSED;
        }

        int percentage = (int) (((double) upperCount / letterCount) * 100);
        if (percentage >= config.capsThresholdPercent()) {
            return config.capsAction() == ChatCapsAction.BLOCK
                    ? SpamCheckResult.BLOCKED_CAPS
                    : SpamCheckResult.WARNED_CAPS;
        }

        return SpamCheckResult.PASSED;
    }

    public void evict(UUID uuid) {
        spamRecords.remove(uuid);
    }

    public void clear() {
        spamRecords.clear();
    }
}
