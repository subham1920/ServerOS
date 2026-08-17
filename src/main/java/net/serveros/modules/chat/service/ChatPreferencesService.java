package net.serveros.modules.chat.service;

import net.serveros.core.storage.StorageService;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatPreferences;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing persistent player chat channel preferences, mention settings, and ignore lists.
 */
public class ChatPreferencesService {

    private final StorageService storageService;
    private final ConcurrentHashMap<UUID, ChatPreferences> cache = new ConcurrentHashMap<>();

    public ChatPreferencesService(StorageService storageService) {
        this.storageService = Objects.requireNonNull(storageService, "storageService cannot be null");
    }

    public ChatPreferences getPreferences(UUID playerUuid) {
        return cache.computeIfAbsent(playerUuid, ChatPreferences::defaults);
    }

    public CompletableFuture<ChatPreferences> loadPreferences(UUID playerUuid) {
        ChatPreferences cached = cache.get(playerUuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return storageService.loadData("chat-preferences", playerUuid.toString()).thenApplyAsync(optData -> {
            if (optData.isPresent()) {
                try {
                    ChatPreferences prefs = ChatPreferences.deserialize(optData.get());
                    cache.put(playerUuid, prefs);
                    return prefs;
                } catch (Exception ignored) {}
            }
            ChatPreferences def = ChatPreferences.defaults(playerUuid);
            cache.put(playerUuid, def);
            return def;
        });
    }

    public CompletableFuture<Void> savePreferences(ChatPreferences preferences) {
        Objects.requireNonNull(preferences, "preferences cannot be null");
        cache.put(preferences.playerUuid(), preferences);
        return storageService.saveData("chat-preferences", preferences.playerUuid().toString(), preferences.serialize());
    }

    public CompletableFuture<Void> setActiveChannel(UUID playerUuid, ChatChannel channel) {
        ChatPreferences current = getPreferences(playerUuid);
        return savePreferences(current.withChannel(channel));
    }

    public CompletableFuture<Void> setMentionSounds(UUID playerUuid, boolean enabled) {
        ChatPreferences current = getPreferences(playerUuid);
        return savePreferences(current.withMentionSounds(enabled));
    }

    public CompletableFuture<Void> ignorePlayer(UUID playerUuid, UUID targetUuid) {
        ChatPreferences current = getPreferences(playerUuid);
        return savePreferences(current.withIgnored(targetUuid));
    }

    public CompletableFuture<Void> unignorePlayer(UUID playerUuid, UUID targetUuid) {
        ChatPreferences current = getPreferences(playerUuid);
        return savePreferences(current.withoutIgnored(targetUuid));
    }

    public void evict(UUID playerUuid) {
        cache.remove(playerUuid);
    }

    public void clear() {
        cache.clear();
    }
}
