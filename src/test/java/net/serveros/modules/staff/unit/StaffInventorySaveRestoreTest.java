package net.serveros.modules.staff.unit;

import net.serveros.modules.staff.model.StaffModeState;
import net.serveros.modules.staff.model.StaffSession;
import org.bukkit.GameMode;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class StaffInventorySaveRestoreTest {

    @Test
    @DisplayName("Should handle empty byte arrays safely during restore")
    void shouldHandleEmptyArrays() {
        UUID uuid = UUID.randomUUID();
        StaffSession session = new StaffSession(
                uuid,
                UUID.randomUUID(),
                1,
                System.currentTimeMillis(),
                "1.0.0",
                StaffModeState.ENABLED,
                new byte[0],
                new byte[0],
                new byte[0],
                GameMode.SURVIVAL,
                null,
                "world",
                0, 64, 0, 0, 0,
                20.0, 20, 20.0f, 0.0f, 0,
                false, false, 0, 0.0f,
                false, false, null
        );

        ItemStack[] mainItems = session.getMainItems();
        assertNotNull(mainItems);
        assertEquals(36, mainItems.length);

        ItemStack[] armorItems = session.getArmorItems();
        assertNotNull(armorItems);
        assertEquals(4, armorItems.length);
    }
}
