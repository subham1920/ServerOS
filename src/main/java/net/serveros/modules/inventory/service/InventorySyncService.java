package net.serveros.modules.inventory.service;

import net.serveros.ServerOSPlugin;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing live bi-directional synchronization between online players and active
 * administrative viewer GUI sessions.
 */
public class InventorySyncService {

    private final ServerOSPlugin plugin;
    private final Map<UUID, Set<Runnable>> activeRefreshCallbacks = new ConcurrentHashMap<>();

    public InventorySyncService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void registerViewer(UUID targetUuid, Runnable refreshCallback) {
        if (targetUuid == null || refreshCallback == null) return;
        activeRefreshCallbacks.computeIfAbsent(targetUuid, k -> Collections.newSetFromMap(new ConcurrentHashMap<>()))
                .add(refreshCallback);
    }

    public void unregisterViewer(UUID targetUuid, Runnable refreshCallback) {
        if (targetUuid == null || refreshCallback == null) return;
        Set<Runnable> set = activeRefreshCallbacks.get(targetUuid);
        if (set != null) {
            set.remove(refreshCallback);
            if (set.isEmpty()) {
                activeRefreshCallbacks.remove(targetUuid);
            }
        }
    }

    public boolean hasActiveViewers(UUID targetUuid) {
        if (targetUuid == null) return false;
        Set<Runnable> set = activeRefreshCallbacks.get(targetUuid);
        return set != null && !set.isEmpty();
    }

    public void notifyTargetInventoryChanged(UUID targetUuid) {
        if (targetUuid == null) return;
        Set<Runnable> set = activeRefreshCallbacks.get(targetUuid);
        if (set == null || set.isEmpty()) return;

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            for (Runnable callback : set) {
                try {
                    callback.run();
                } catch (Throwable ignored) {
                }
            }
        });
    }

    public void shutdown() {
        activeRefreshCallbacks.clear();
    }
}
