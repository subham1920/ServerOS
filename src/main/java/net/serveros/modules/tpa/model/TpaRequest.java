package net.serveros.modules.tpa.model;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Thread-safe domain model representing a temporary teleport request between two players.
 */
public class TpaRequest {

    private final UUID requestId;
    private final UUID requesterUuid;
    private final String requesterName;
    private final UUID targetUuid;
    private final String targetName;
    private final TpaType type;
    private final long createdAt;
    private final long expiresAt;
    private final AtomicReference<TpaState> state;

    public TpaRequest(UUID requestId, UUID requesterUuid, String requesterName, UUID targetUuid, String targetName, TpaType type, long createdAt, long expiresAt) {
        this.requestId = Objects.requireNonNull(requestId, "requestId cannot be null");
        this.requesterUuid = Objects.requireNonNull(requesterUuid, "requesterUuid cannot be null");
        this.requesterName = Objects.requireNonNull(requesterName, "requesterName cannot be null");
        this.targetUuid = Objects.requireNonNull(targetUuid, "targetUuid cannot be null");
        this.targetName = Objects.requireNonNull(targetName, "targetName cannot be null");
        this.type = Objects.requireNonNull(type, "type cannot be null");
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
        this.state = new AtomicReference<>(TpaState.PENDING);
    }

    public static TpaRequest create(UUID requesterUuid, String requesterName, UUID targetUuid, String targetName, TpaType type, int expirationSeconds) {
        long now = System.currentTimeMillis();
        long expiresAt = now + (expirationSeconds * 1000L);
        return new TpaRequest(UUID.randomUUID(), requesterUuid, requesterName, targetUuid, targetName, type, now, expiresAt);
    }

    public UUID getRequestId() {
        return requestId;
    }

    public UUID getRequesterUuid() {
        return requesterUuid;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public UUID getTargetUuid() {
        return targetUuid;
    }

    public String getTargetName() {
        return targetName;
    }

    public TpaType getType() {
        return type;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getExpiresAt() {
        return expiresAt;
    }

    public TpaState getState() {
        return state.get();
    }

    /**
     * Atomically transitions the request state from expected to newState.
     *
     * @param expected Expected current state
     * @param newState Target new state
     * @return true if the transition succeeded, false if current state was not expected
     */
    public boolean transition(TpaState expected, TpaState newState) {
        return state.compareAndSet(expected, newState);
    }

    public boolean isExpired() {
        return System.currentTimeMillis() >= expiresAt;
    }

    public long getRemainingSeconds() {
        return Math.max(0, (expiresAt - System.currentTimeMillis()) / 1000);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        TpaRequest that = (TpaRequest) o;
        return requestId.equals(that.requestId);
    }

    @Override
    public int hashCode() {
        return requestId.hashCode();
    }
}
