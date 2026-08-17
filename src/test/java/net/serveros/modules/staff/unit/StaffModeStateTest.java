package net.serveros.modules.staff.unit;

import net.serveros.modules.staff.model.StaffModeState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StaffModeStateTest {

    @Test
    @DisplayName("Should verify all StaffModeState values")
    void shouldVerifyStates() {
        assertEquals(5, StaffModeState.values().length);
        assertEquals(StaffModeState.DISABLED, StaffModeState.valueOf("DISABLED"));
        assertEquals(StaffModeState.ENABLING, StaffModeState.valueOf("ENABLING"));
        assertEquals(StaffModeState.ENABLED, StaffModeState.valueOf("ENABLED"));
        assertEquals(StaffModeState.DISABLING, StaffModeState.valueOf("DISABLING"));
        assertEquals(StaffModeState.RECOVERING, StaffModeState.valueOf("RECOVERING"));
    }
}
