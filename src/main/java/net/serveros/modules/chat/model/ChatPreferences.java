package net.serveros.modules.chat.model;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Domain record managing persistent individual player chat preferences and ignore lists.
 */
public record ChatPreferences(
        UUID playerUuid,
        ChatChannel activeChannel,
        boolean mentionSoundsEnabled,
        Set<UUID> ignoredPlayers
) {
    public ChatPreferences {
        Objects.requireNonNull(playerUuid, "playerUuid cannot be null");
        activeChannel = activeChannel != null ? activeChannel : ChatChannel.GLOBAL;
        ignoredPlayers = (ignoredPlayers != null) ? Set.copyOf(ignoredPlayers) : Set.of();
    }

    public static ChatPreferences defaults(UUID playerUuid) {
        return new ChatPreferences(playerUuid, ChatChannel.GLOBAL, true, Set.of());
    }

    public boolean isIgnored(UUID targetUuid) {
        return targetUuid != null && ignoredPlayers.contains(targetUuid);
    }

    public ChatPreferences withChannel(ChatChannel channel) {
        return new ChatPreferences(playerUuid, channel, mentionSoundsEnabled, ignoredPlayers);
    }

    public ChatPreferences withMentionSounds(boolean enabled) {
        return new ChatPreferences(playerUuid, activeChannel, enabled, ignoredPlayers);
    }

    public ChatPreferences withIgnored(UUID targetUuid) {
        Set<UUID> updated = new HashSet<>(ignoredPlayers);
        updated.add(targetUuid);
        return new ChatPreferences(playerUuid, activeChannel, mentionSoundsEnabled, updated);
    }

    public ChatPreferences withoutIgnored(UUID targetUuid) {
        Set<UUID> updated = new HashSet<>(ignoredPlayers);
        updated.remove(targetUuid);
        return new ChatPreferences(playerUuid, activeChannel, mentionSoundsEnabled, updated);
    }

    public Map<String, Object> serialize() {
        return Map.of(
                "playerUuid", playerUuid.toString(),
                "activeChannel", activeChannel.name(),
                "mentionSoundsEnabled", mentionSoundsEnabled,
                "ignoredPlayers", ignoredPlayers.stream().map(UUID::toString).toList()
        );
    }

    @SuppressWarnings("unchecked")
    public static ChatPreferences deserialize(Map<String, Object> map) {
        if (map == null || map.isEmpty()) {
            throw new IllegalArgumentException("Serialized map cannot be null or empty");
        }
        UUID uuid = UUID.fromString((String) map.get("playerUuid"));
        String channelStr = (String) map.getOrDefault("activeChannel", "GLOBAL");
        ChatChannel channel = ChatChannel.fromString(channelStr, ChatChannel.GLOBAL);
        boolean mentionSounds = map.get("mentionSoundsEnabled") instanceof Boolean b ? b : true;

        Set<UUID> ignored = new HashSet<>();
        Object rawIgnored = map.get("ignoredPlayers");
        if (rawIgnored instanceof List<?> list) {
            for (Object obj : list) {
                if (obj instanceof String s) {
                    try {
                        ignored.add(UUID.fromString(s));
                    } catch (IllegalArgumentException ignoredEx) {}
                }
            }
        }

        return new ChatPreferences(uuid, channel, mentionSounds, ignored);
    }
}
