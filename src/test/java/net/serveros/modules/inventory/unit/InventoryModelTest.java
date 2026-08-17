package net.serveros.modules.inventory.unit;

import net.serveros.modules.inventory.model.InventorySnapshot;
import net.serveros.modules.inventory.model.InventoryType;
import net.serveros.modules.inventory.model.InventoryViewMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class InventoryModelTest {

    @Test
    @DisplayName("Should serialize and deserialize InventorySnapshot correctly")
    void shouldSerializeAndDeserializeSnapshot() {
        UUID targetUuid = UUID.randomUUID();
        InventorySnapshot snapshot = new InventorySnapshot(
                targetUuid,
                "TestPlayer",
                1718000000000L,
                2,
                new byte[]{1, 2, 3},
                new byte[]{4, 5},
                new byte[]{6},
                new byte[]{7, 8, 9},
                18.5,
                19,
                30,
                0.45f
        );

        Map<String, Object> serialized = snapshot.serialize();
        assertNotNull(serialized);
        assertEquals(targetUuid.toString(), serialized.get("targetUuid"));
        assertEquals("TestPlayer", serialized.get("targetName"));

        InventorySnapshot deserialized = InventorySnapshot.deserialize(serialized);
        assertNotNull(deserialized);
        assertEquals(targetUuid, deserialized.targetUuid());
        assertEquals("TestPlayer", deserialized.targetName());
        assertEquals(1718000000000L, deserialized.snapshotTimestamp());
        assertEquals(2, deserialized.snapshotVersion());
        assertArrayEquals(new byte[]{1, 2, 3}, deserialized.mainInventoryBytes());
        assertArrayEquals(new byte[]{4, 5}, deserialized.armorBytes());
        assertArrayEquals(new byte[]{6}, deserialized.offhandBytes());
        assertArrayEquals(new byte[]{7, 8, 9}, deserialized.enderChestBytes());
        assertEquals(18.5, deserialized.health());
        assertEquals(19, deserialized.foodLevel());
        assertEquals(30, deserialized.level());
        assertEquals(0.45f, deserialized.exp());
    }

    @Test
    @DisplayName("Should verify inventory types and view modes")
    void shouldVerifyEnums() {
        assertEquals(4, InventoryType.values().length);
        assertEquals(3, InventoryViewMode.values().length);
        assertEquals(InventoryViewMode.READ_ONLY, InventoryViewMode.valueOf("READ_ONLY"));
        assertEquals(InventoryViewMode.EDIT, InventoryViewMode.valueOf("EDIT"));
    }
}
