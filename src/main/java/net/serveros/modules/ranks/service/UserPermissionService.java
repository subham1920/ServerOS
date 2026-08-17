package net.serveros.modules.ranks.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service managing user-specific direct permission overrides for Internal mode.
 */
public class UserPermissionService {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final Map<UUID, Map<String, Boolean>> userOverridesCache = new ConcurrentHashMap<>();
    private final ExecutorService ioExecutor = Executors.newVirtualThreadPerTaskExecutor();

    public UserPermissionService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
    }

    public CompletableFuture<Map<String, Boolean>> getUserPermissions(UUID playerUuid) {
        if (playerUuid == null) return CompletableFuture.completedFuture(Collections.emptyMap());

        Map<String, Boolean> cached = userOverridesCache.get(playerUuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(Collections.unmodifiableMap(cached));
        }

        return storageService.loadData("user-permissions", playerUuid.toString()).thenApplyAsync(optData -> {
            Map<String, Boolean> map = new LinkedHashMap<>();
            if (optData.isPresent()) {
                for (Map.Entry<String, Object> entry : optData.get().entrySet()) {
                    map.put(entry.getKey().toLowerCase(Locale.ROOT).trim(), Boolean.TRUE.equals(entry.getValue()));
                }
            }
            userOverridesCache.put(playerUuid, map);
            return Collections.unmodifiableMap(map);
        }, ioExecutor);
    }

    public CompletableFuture<Boolean> setUserPermission(UUID playerUuid, String node, boolean value) {
        if (playerUuid == null || node == null || node.isBlank()) {
            return CompletableFuture.completedFuture(false);
        }

        String normalizedNode = node.toLowerCase(Locale.ROOT).trim();
        Map<String, Boolean> map = userOverridesCache.computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>());
        map.put(normalizedNode, value);

        Map<String, Object> serialized = new LinkedHashMap<>(map);
        return storageService.saveData("user-permissions", playerUuid.toString(), serialized).thenApply(v -> true);
    }

    public CompletableFuture<Boolean> unsetUserPermission(UUID playerUuid, String node) {
        if (playerUuid == null || node == null || node.isBlank()) {
            return CompletableFuture.completedFuture(false);
        }

        String normalizedNode = node.toLowerCase(Locale.ROOT).trim();
        Map<String, Boolean> map = userOverridesCache.computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>());
        map.remove(normalizedNode);

        Map<String, Object> serialized = new LinkedHashMap<>(map);
        return storageService.saveData("user-permissions", playerUuid.toString(), serialized).thenApply(v -> true);
    }

    public Map<String, Boolean> getCachedUserPermissions(UUID playerUuid) {
        return userOverridesCache.getOrDefault(playerUuid, Collections.emptyMap());
    }

    public void invalidateCache(UUID playerUuid) {
        if (playerUuid != null) {
            userOverridesCache.remove(playerUuid);
        }
    }

    public void shutdown() {
        userOverridesCache.clear();
        ioExecutor.shutdown();
    }
}
