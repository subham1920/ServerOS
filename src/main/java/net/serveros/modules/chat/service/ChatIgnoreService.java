package net.serveros.modules.chat.service;

import net.serveros.modules.chat.model.ChatPreferences;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Service managing player ignore lists and filtering ignored message recipients.
 */
public class ChatIgnoreService {

    private final ChatPreferencesService preferencesService;

    public ChatIgnoreService(ChatPreferencesService preferencesService) {
        this.preferencesService = Objects.requireNonNull(preferencesService, "preferencesService cannot be null");
    }

    public boolean isIgnored(UUID viewerUuid, UUID senderUuid) {
        if (viewerUuid == null || senderUuid == null) return false;
        if (viewerUuid.equals(senderUuid)) return false;

        ChatPreferences prefs = preferencesService.getPreferences(viewerUuid);
        return prefs.isIgnored(senderUuid);
    }

    public CompletableFuture<Void> ignorePlayer(UUID viewerUuid, UUID targetUuid) {
        return preferencesService.ignorePlayer(viewerUuid, targetUuid);
    }

    public CompletableFuture<Void> unignorePlayer(UUID viewerUuid, UUID targetUuid) {
        return preferencesService.unignorePlayer(viewerUuid, targetUuid);
    }

    public Set<UUID> getIgnoredPlayers(UUID viewerUuid) {
        return preferencesService.getPreferences(viewerUuid).ignoredPlayers();
    }
}
