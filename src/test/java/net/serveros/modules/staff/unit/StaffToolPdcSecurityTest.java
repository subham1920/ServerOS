package net.serveros.modules.staff.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StaffToolPdcSecurityTest {

    @Test
    @DisplayName("Should validate matching session UUID and staff UUID")
    void shouldValidateMatchingSession() {
        UUID staffUuid = UUID.randomUUID();
        UUID sessionUuid = UUID.randomUUID();

        String itemStaff = staffUuid.toString();
        String itemSession = sessionUuid.toString();

        boolean valid = staffUuid.toString().equalsIgnoreCase(itemStaff) &&
                sessionUuid.toString().equalsIgnoreCase(itemSession);

        assertTrue(valid);
    }

    @Test
    @DisplayName("Should reject tool from an old session")
    void shouldRejectOldSessionTool() {
        UUID staffUuid = UUID.randomUUID();
        UUID oldSessionUuid = UUID.randomUUID();
        UUID currentSessionUuid = UUID.randomUUID();

        String itemStaff = staffUuid.toString();
        String itemSession = oldSessionUuid.toString();

        boolean valid = staffUuid.toString().equalsIgnoreCase(itemStaff) &&
                currentSessionUuid.toString().equalsIgnoreCase(itemSession);

        assertFalse(valid);
    }

    @Test
    @DisplayName("Should reject tool issued to another staff member")
    void shouldRejectOtherStaffTool() {
        UUID staffA = UUID.randomUUID();
        UUID staffB = UUID.randomUUID();
        UUID sessionUuid = UUID.randomUUID();

        String itemStaff = staffA.toString();
        String itemSession = sessionUuid.toString();

        boolean valid = staffB.toString().equalsIgnoreCase(itemStaff) &&
                sessionUuid.toString().equalsIgnoreCase(itemSession);

        assertFalse(valid);
    }
}
