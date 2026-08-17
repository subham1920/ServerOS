package net.serveros.modules.inventory.unit;

import net.serveros.modules.inventory.model.InventoryType;
import net.serveros.modules.inventory.model.PendingInventoryUpdate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class PendingInventoryUpdateTest {

    @Test
    @DisplayName("Should serialize and deserialize PendingInventoryUpdate correctly")
    void shouldSerializeAndDeserializePendingUpdate() {
        UUID targetUuid = UUID.randomUUID();
        UUID actorUuid = UUID.randomUUID();

        PendingInventoryUpdate update = PendingInventoryUpdate.create(
                targetUuid,
                InventoryType.MAIN,
                5,
                new byte[]{10, 20},
                new byte[]{30, 40},
                actorUuid,
                "AdminUser",
                3
        );

        Map<String, Object> map = update.serialize();
        assertNotNull(map);
        assertEquals(targetUuid.toString(), map.get("targetUuid"));
        assertEquals("MAIN", map.get("inventoryType"));
        assertEquals(5, map.get("slot"));

        PendingInventoryUpdate deserialized = PendingInventoryUpdate.deserialize(map);
        assertNotNull(deserialized);
        assertEquals(update.operationId(), deserialized.operationId());
        assertEquals(targetUuid, deserialized.targetUuid());
        assertEquals(InventoryType.MAIN, deserialized.inventoryType());
        assertEquals(5, deserialized.slot());
        assertArrayEquals(new byte[]{10, 20}, deserialized.expectedItemBytes());
        assertArrayEquals(new byte[]{30, 40}, deserialized.requestedItemBytes());
        assertEquals(actorUuid, deserialized.actorUuid());
        assertEquals("AdminUser", deserialized.actorName());
        assertEquals(3, deserialized.snapshotVersion());
    }
}
