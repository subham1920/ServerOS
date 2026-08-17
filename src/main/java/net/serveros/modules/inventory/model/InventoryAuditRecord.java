package net.serveros.modules.inventory.model;

import net.serveros.core.util.ValidationUtils;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Immutable audit record tracking administrative inventory inspections and mutations.
 */
public record InventoryAuditRecord(
        UUID auditId,
        UUID actorUuid,
        String actorName,
        UUID targetUuid,
        String targetName,
        InventoryType inventoryType,
        int slot,
        String action,
        String oldItemSummary,
        String newItemSummary,
        long timestamp,
        String status
) {
    public InventoryAuditRecord {
        Objects.requireNonNull(auditId, "auditId cannot be null");
        actorUuid = (actorUuid != null) ? actorUuid : new UUID(0L, 0L);
        actorName = (actorName != null && !actorName.isBlank()) ? actorName : "Console";
        Objects.requireNonNull(targetUuid, "targetUuid cannot be null");
        targetName = (targetName != null && !targetName.isBlank()) ? targetName : "Unknown";
        Objects.requireNonNull(inventoryType, "inventoryType cannot be null");
        action = (action != null) ? action : "MODIFY";
        oldItemSummary = (oldItemSummary != null) ? oldItemSummary : "AIR";
        newItemSummary = (newItemSummary != null) ? newItemSummary : "AIR";
        status = (status != null) ? status : "APPLIED";
    }

    public static InventoryAuditRecord create(
            UUID actorUuid,
            String actorName,
            UUID targetUuid,
            String targetName,
            InventoryType inventoryType,
            int slot,
            String action,
            String oldItemSummary,
            String newItemSummary,
            String status
    ) {
        return new InventoryAuditRecord(
                UUID.randomUUID(),
                actorUuid,
                actorName,
                targetUuid,
                targetName,
                inventoryType,
                slot,
                action,
                oldItemSummary,
                newItemSummary,
                System.currentTimeMillis(),
                status
        );
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("auditId", auditId.toString());
        map.put("actorUuid", actorUuid.toString());
        map.put("actorName", actorName);
        map.put("targetUuid", targetUuid.toString());
        map.put("targetName", targetName);
        map.put("inventoryType", inventoryType.name());
        map.put("slot", slot);
        map.put("action", action);
        map.put("oldItemSummary", oldItemSummary);
        map.put("newItemSummary", newItemSummary);
        map.put("timestamp", timestamp);
        map.put("status", status);
        return map;
    }

    public static InventoryAuditRecord deserialize(Map<String, Object> map) {
        if (map == null) return null;

        try {
            UUID auditId = ValidationUtils.parseUUID(String.valueOf(map.get("auditId")));
            if (auditId == null) auditId = UUID.randomUUID();

            UUID actorUuid = ValidationUtils.parseUUID(String.valueOf(map.get("actorUuid")));
            if (actorUuid == null) actorUuid = new UUID(0L, 0L);

            String actorName = map.containsKey("actorName") ? String.valueOf(map.get("actorName")) : "Console";
            UUID targetUuid = ValidationUtils.parseUUID(String.valueOf(map.get("targetUuid")));
            if (targetUuid == null) return null;

            String targetName = map.containsKey("targetName") ? String.valueOf(map.get("targetName")) : "Unknown";
            InventoryType type = InventoryType.valueOf(String.valueOf(map.get("inventoryType")));
            int slot = map.containsKey("slot") ? ((Number) map.get("slot")).intValue() : 0;
            String action = map.containsKey("action") ? String.valueOf(map.get("action")) : "MODIFY";
            String oldItem = map.containsKey("oldItemSummary") ? String.valueOf(map.get("oldItemSummary")) : "AIR";
            String newItem = map.containsKey("newItemSummary") ? String.valueOf(map.get("newItemSummary")) : "AIR";
            long timestamp = map.containsKey("timestamp") ? ((Number) map.get("timestamp")).longValue() : System.currentTimeMillis();
            String status = map.containsKey("status") ? String.valueOf(map.get("status")) : "APPLIED";

            return new InventoryAuditRecord(
                    auditId,
                    actorUuid,
                    actorName,
                    targetUuid,
                    targetName,
                    type,
                    slot,
                    action,
                    oldItem,
                    newItem,
                    timestamp,
                    status
            );
        } catch (Exception e) {
            return null;
        }
    }
}
