package net.serveros.modules.scoreboard.service;

import net.serveros.core.storage.StorageService;
import net.serveros.modules.scoreboard.model.ScoreboardPreference;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing persistent player personal toggle preferences without modifying PlayerProfile.
 */
public class ScoreboardPreferenceService {

    private final StorageService storageService;
    private final ConcurrentHashMap<UUID, ScoreboardPreference> cache = new ConcurrentHashMap<>();

    public ScoreboardPreferenceService(StorageService storageService) {
        this.storageService = Objects.requireNonNull(storageService, "storageService cannot be null");
    }

    public boolean isScoreboardEnabled(UUID playerUuid) {
        ScoreboardPreference pref = cache.get(playerUuid);
        return pref != null ? pref.scoreboardEnabled() : true;
    }

    public ScoreboardPreference getPreferences(UUID playerUuid) {
        return cache.computeIfAbsent(playerUuid, ScoreboardPreference::defaults);
    }

    public CompletableFuture<ScoreboardPreference> loadPreferences(UUID playerUuid) {
        ScoreboardPreference cached = cache.get(playerUuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return storageService.loadData("scoreboard-preferences", playerUuid.toString()).thenApplyAsync(optData -> {
            if (optData.isPresent()) {
                try {
                    ScoreboardPreference pref = ScoreboardPreference.deserialize(optData.get());
                    cache.put(playerUuid, pref);
                    return pref;
                } catch (Exception ignored) {}
            }
            ScoreboardPreference def = ScoreboardPreference.defaults(playerUuid);
            cache.put(playerUuid, def);
            return def;
        });
    }

    public CompletableFuture<Void> savePreferences(ScoreboardPreference preference) {
        Objects.requireNonNull(preference, "preference cannot be null");
        cache.put(preference.playerUuid(), preference);
        return storageService.saveData("scoreboard-preferences", preference.playerUuid().toString(), preference.serialize());
    }

    public CompletableFuture<Void> setScoreboardEnabled(UUID playerUuid, boolean enabled) {
        ScoreboardPreference updated = new ScoreboardPreference(playerUuid, enabled);
        return savePreferences(updated);
    }

    public void evict(UUID playerUuid) {
        cache.remove(playerUuid);
    }

    public void clear() {
        cache.clear();
    }
}
