package net.serveros.modules.staff.unit;

import net.serveros.modules.staff.model.StaffToolType;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class StaffToolTypeTest {

    @Test
    @DisplayName("Should verify all 9 staff tool types, slots, and materials")
    void shouldVerifyAllTools() {
        StaffToolType[] tools = StaffToolType.values();
        assertEquals(9, tools.length);

        for (int slot = 0; slot < 9; slot++) {
            final int s = slot;
            StaffToolType match = null;
            for (StaffToolType t : tools) {
                if (t.getDefaultSlot() == s) {
                    match = t;
                    break;
                }
            }
            assertNotNull(match, "Tool must exist for slot " + slot);
            assertNotNull(match.getDefaultMaterial());
            assertNotNull(match.getPermission());
            assertNotNull(match.getDisplayName());
        }
    }
}
