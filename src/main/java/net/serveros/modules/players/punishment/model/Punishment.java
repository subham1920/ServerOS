package net.serveros.modules.players.punishment.model;

import net.serveros.core.util.ValidationUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable domain record representing a punishment or moderation event.
 *
 * @param punishmentId  Unique punishment UUID
 * @param targetUuid    Authoritative target player UUID
 * @param targetName    Target username at time of punishment
 * @param actorUuid     UUID of staff actor (or 0000... for Console)
 * @param actorName     Staff actor username
 * @param type          Punishment classification
 * @param reason        Reason for the punishment
 * @param issuedAt      Epoch millisecond timestamp of issuance
 * @param expiresAt     Epoch millisecond timestamp of expiration (-1 for permanent/instant)
 * @param active        Whether the punishment remains active (unrevoked)
 * @param revokedByUuid UUID of staff who revoked this punishment
 * @param revokedReason Reason for revocation
 * @param revokedAt     Epoch millisecond timestamp of revocation
 */
public record Punishment(
        UUID punishmentId,
        UUID targetUuid,
        String targetName,
        UUID actorUuid,
        String actorName,
        PunishmentType type,
        String reason,
        long issuedAt,
        long expiresAt,
        boolean active,
        UUID revokedByUuid,
        String revokedReason,
        long revokedAt
) {
    public Punishment {
        Objects.requireNonNull(punishmentId, "punishmentId cannot be null");
        Objects.requireNonNull(targetUuid, "targetUuid cannot be null");
        targetName = (targetName == null || targetName.isBlank()) ? "Unknown" : targetName;
        actorUuid = (actorUuid == null) ? new UUID(0L, 0L) : actorUuid;
        actorName = (actorName == null || actorName.isBlank()) ? "Console" : actorName;
        Objects.requireNonNull(type, "type cannot be null");
        reason = (reason == null || reason.isBlank()) ? "No reason specified" : reason;
    }

    public static Punishment create(
            UUID targetUuid,
            String targetName,
            UUID actorUuid,
            String actorName,
            PunishmentType type,
            String reason,
            long durationMillis
    ) {
        long now = System.currentTimeMillis();
        long expiresAt = (durationMillis > 0) ? now + durationMillis : -1L;
        boolean active = type.isRestrictive() || type == PunishmentType.WARN;

        return new Punishment(
                UUID.randomUUID(),
                targetUuid,
                targetName,
                actorUuid,
                actorName,
                type,
                reason,
                now,
                expiresAt,
                active,
                null,
                null,
                0L
        );
    }

    public boolean isPermanent() {
        return expiresAt <= 0;
    }

    public boolean isExpired() {
        return !isPermanent() && System.currentTimeMillis() >= expiresAt;
    }

    public boolean isEffective() {
        return type.isRestrictive() && active && !isExpired();
    }

    public Punishment withRevoked(UUID staffUuid, String revokeReason) {
        return new Punishment(
                punishmentId,
                targetUuid,
                targetName,
                actorUuid,
                actorName,
                type,
                reason,
                issuedAt,
                expiresAt,
                false,
                staffUuid != null ? staffUuid : new UUID(0L, 0L),
                revokeReason != null ? revokeReason : "Revoked by staff",
                System.currentTimeMillis()
        );
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("punishmentId", punishmentId.toString());
        map.put("targetUuid", targetUuid.toString());
        map.put("targetName", targetName);
        map.put("actorUuid", actorUuid.toString());
        map.put("actorName", actorName);
        map.put("type", type.name());
        map.put("reason", reason);
        map.put("issuedAt", issuedAt);
        map.put("expiresAt", expiresAt);
        map.put("active", active);
        if (revokedByUuid != null) {
            map.put("revokedByUuid", revokedByUuid.toString());
        }
        if (revokedReason != null) {
            map.put("revokedReason", revokedReason);
        }
        map.put("revokedAt", revokedAt);
        return map;
    }

    public static Punishment deserialize(Map<String, Object> map) {
        if (map == null) return null;

        try {
            String punishmentIdStr = String.valueOf(map.get("punishmentId"));
            UUID punishmentId = ValidationUtils.parseUUID(punishmentIdStr);
            if (punishmentId == null) punishmentId = UUID.randomUUID();

            String targetUuidStr = String.valueOf(map.get("targetUuid"));
            UUID targetUuid = ValidationUtils.parseUUID(targetUuidStr);
            if (targetUuid == null) return null;

            String targetName = map.containsKey("targetName") ? String.valueOf(map.get("targetName")) : "Unknown";
            String actorUuidStr = map.containsKey("actorUuid") ? String.valueOf(map.get("actorUuid")) : null;
            UUID actorUuid = ValidationUtils.parseUUID(actorUuidStr);
            if (actorUuid == null) actorUuid = new UUID(0L, 0L);

            String actorName = map.containsKey("actorName") ? String.valueOf(map.get("actorName")) : "Console";
            PunishmentType type = PunishmentType.valueOf(String.valueOf(map.get("type")));
            String reason = map.containsKey("reason") ? String.valueOf(map.get("reason")) : "No reason specified";

            long issuedAt = map.containsKey("issuedAt") ? ((Number) map.get("issuedAt")).longValue() : System.currentTimeMillis();
            long expiresAt = map.containsKey("expiresAt") ? ((Number) map.get("expiresAt")).longValue() : -1L;
            boolean active = !map.containsKey("active") || Boolean.parseBoolean(String.valueOf(map.get("active")));

            UUID revokedByUuid = map.containsKey("revokedByUuid") ? ValidationUtils.parseUUID(String.valueOf(map.get("revokedByUuid"))) : null;
            String revokedReason = map.containsKey("revokedReason") ? String.valueOf(map.get("revokedReason")) : null;
            long revokedAt = map.containsKey("revokedAt") ? ((Number) map.get("revokedAt")).longValue() : 0L;

            return new Punishment(
                    punishmentId,
                    targetUuid,
                    targetName,
                    actorUuid,
                    actorName,
                    type,
                    reason,
                    issuedAt,
                    expiresAt,
                    active,
                    revokedByUuid,
                    revokedReason,
                    revokedAt
            );
        } catch (Exception e) {
            return null;
        }
    }
}
