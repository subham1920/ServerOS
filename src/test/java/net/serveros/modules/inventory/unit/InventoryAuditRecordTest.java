package net.serveros.modules.inventory.unit;

import net.serveros.modules.inventory.model.InventoryAuditRecord;
import net.serveros.modules.inventory.model.InventoryType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InventoryAuditRecordTest {

    @Test
    @DisplayName("Should serialize and deserialize InventoryAuditRecord correctly")
    void shouldSerializeAndDeserializeAuditRecord() {
        UUID actorUuid = UUID.randomUUID();
        UUID targetUuid = UUID.randomUUID();

        InventoryAuditRecord record = InventoryAuditRecord.create(
                actorUuid,
                "AdminUser",
                targetUuid,
                "TargetPlayer",
                InventoryType.ARMOR,
                0,
                "TAKE",
                "DIAMOND_HELMET x1",
                "AIR",
                "APPLIED"
        );

        Map<String, Object> map = record.serialize();
        assertNotNull(map);
        assertEquals(actorUuid.toString(), map.get("actorUuid"));
        assertEquals(targetUuid.toString(), map.get("targetUuid"));
        assertEquals("ARMOR", map.get("inventoryType"));
        assertEquals("TAKE", map.get("action"));

        InventoryAuditRecord deserialized = InventoryAuditRecord.deserialize(map);
        assertNotNull(deserialized);
        assertEquals(record.auditId(), deserialized.auditId());
        assertEquals(actorUuid, deserialized.actorUuid());
        assertEquals("AdminUser", deserialized.actorName());
        assertEquals(targetUuid, deserialized.targetUuid());
        assertEquals("TargetPlayer", deserialized.targetName());
        assertEquals(InventoryType.ARMOR, deserialized.inventoryType());
        assertEquals(0, deserialized.slot());
        assertEquals("TAKE", deserialized.action());
        assertEquals("DIAMOND_HELMET x1", deserialized.oldItemSummary());
        assertEquals("AIR", deserialized.newItemSummary());
        assertEquals("APPLIED", deserialized.status());
    }
}
