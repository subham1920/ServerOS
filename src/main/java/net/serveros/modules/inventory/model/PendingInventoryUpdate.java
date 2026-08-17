package net.serveros.modules.inventory.model;

import net.serveros.core.util.ValidationUtils;

import java.util.*;

/**
 * Immutable domain record representing a slot-level queued offline modification.
 * Applied conflict-safely on the player's next join.
 */
public record PendingInventoryUpdate(
        UUID operationId,
        UUID targetUuid,
        InventoryType inventoryType,
        int slot,
        byte[] expectedItemBytes,
        byte[] requestedItemBytes,
        UUID actorUuid,
        String actorName,
        long timestamp,
        int snapshotVersion
) {
    public PendingInventoryUpdate {
        Objects.requireNonNull(operationId, "operationId cannot be null");
        Objects.requireNonNull(targetUuid, "targetUuid cannot be null");
        Objects.requireNonNull(inventoryType, "inventoryType cannot be null");
        expectedItemBytes = (expectedItemBytes != null) ? expectedItemBytes : new byte[0];
        requestedItemBytes = (requestedItemBytes != null) ? requestedItemBytes : new byte[0];
        actorUuid = (actorUuid != null) ? actorUuid : new UUID(0L, 0L);
        actorName = (actorName != null && !actorName.isBlank()) ? actorName : "Console";
    }

    public static PendingInventoryUpdate create(
            UUID targetUuid,
            InventoryType inventoryType,
            int slot,
            byte[] expectedItemBytes,
            byte[] requestedItemBytes,
            UUID actorUuid,
            String actorName,
            int snapshotVersion
    ) {
        return new PendingInventoryUpdate(
                UUID.randomUUID(),
                targetUuid,
                inventoryType,
                slot,
                expectedItemBytes,
                requestedItemBytes,
                actorUuid,
                actorName,
                System.currentTimeMillis(),
                snapshotVersion
        );
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new HashMap<>();
        map.put("operationId", operationId.toString());
        map.put("targetUuid", targetUuid.toString());
        map.put("inventoryType", inventoryType.name());
        map.put("slot", slot);
        map.put("expectedItemBase64", Base64.getEncoder().encodeToString(expectedItemBytes));
        map.put("requestedItemBase64", Base64.getEncoder().encodeToString(requestedItemBytes));
        map.put("actorUuid", actorUuid.toString());
        map.put("actorName", actorName);
        map.put("timestamp", timestamp);
        map.put("snapshotVersion", snapshotVersion);
        return map;
    }

    public static PendingInventoryUpdate deserialize(Map<String, Object> map) {
        if (map == null) return null;

        try {
            UUID operationId = ValidationUtils.parseUUID(String.valueOf(map.get("operationId")));
            if (operationId == null) operationId = UUID.randomUUID();

            UUID targetUuid = ValidationUtils.parseUUID(String.valueOf(map.get("targetUuid")));
            if (targetUuid == null) return null;

            InventoryType type = InventoryType.valueOf(String.valueOf(map.get("inventoryType")));
            int slot = ((Number) map.get("slot")).intValue();

            byte[] expectedBytes = map.containsKey("expectedItemBase64") ?
                    Base64.getDecoder().decode(String.valueOf(map.get("expectedItemBase64"))) : new byte[0];
            byte[] requestedBytes = map.containsKey("requestedItemBase64") ?
                    Base64.getDecoder().decode(String.valueOf(map.get("requestedItemBase64"))) : new byte[0];

            UUID actorUuid = ValidationUtils.parseUUID(String.valueOf(map.get("actorUuid")));
            if (actorUuid == null) actorUuid = new UUID(0L, 0L);

            String actorName = map.containsKey("actorName") ? String.valueOf(map.get("actorName")) : "Console";
            long timestamp = map.containsKey("timestamp") ? ((Number) map.get("timestamp")).longValue() : System.currentTimeMillis();
            int version = map.containsKey("snapshotVersion") ? ((Number) map.get("snapshotVersion")).intValue() : 1;

            return new PendingInventoryUpdate(
                    operationId,
                    targetUuid,
                    type,
                    slot,
                    expectedBytes,
                    requestedBytes,
                    actorUuid,
                    actorName,
                    timestamp,
                    version
            );
        } catch (Exception e) {
            return null;
        }
    }
}
