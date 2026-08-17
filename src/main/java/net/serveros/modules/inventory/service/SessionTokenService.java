package net.serveros.modules.inventory.service;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Service managing per-target session tokens and versioning to invalidate stale offline editing
 * callbacks when a player connects or disconnects.
 */
public class SessionTokenService {

    private final Map<UUID, AtomicInteger> sessionTokens = new ConcurrentHashMap<>();

    public int getSessionVersion(UUID targetUuid) {
        if (targetUuid == null) return 1;
        return sessionTokens.computeIfAbsent(targetUuid, k -> new AtomicInteger(1)).get();
    }

    public int incrementSessionVersion(UUID targetUuid) {
        if (targetUuid == null) return 1;
        return sessionTokens.computeIfAbsent(targetUuid, k -> new AtomicInteger(1)).incrementAndGet();
    }

    public boolean isValidToken(UUID targetUuid, int token) {
        if (targetUuid == null) return false;
        AtomicInteger current = sessionTokens.get(targetUuid);
        return current != null && current.get() == token;
    }

    public void clear(UUID targetUuid) {
        if (targetUuid != null) {
            sessionTokens.remove(targetUuid);
        }
    }

    public void shutdown() {
        sessionTokens.clear();
    }
}
