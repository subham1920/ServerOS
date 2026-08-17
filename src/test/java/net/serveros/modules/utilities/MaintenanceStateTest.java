package net.serveros.modules.utilities;

import net.serveros.modules.utilities.model.MaintenanceState;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MaintenanceStateTest {

    @Test
    @DisplayName("Should serialize and deserialize MaintenanceState accurately")
    void testSerializationRoundTrip() {
        UUID actorUuid = UUID.randomUUID();
        MaintenanceState state = MaintenanceState.of(true, "Emergency upgrades", actorUuid, "AdminUser");

        Map<String, Object> map = state.serialize();
        MaintenanceState restored = MaintenanceState.deserialize(map);

        assertEquals(state.enabled(), restored.enabled());
        assertEquals(state.reason(), restored.reason());
        assertEquals(state.actorUuid(), restored.actorUuid());
        assertEquals(state.actorName(), restored.actorName());
        assertEquals(state.schemaVersion(), restored.schemaVersion());
    }

    @Test
    @DisplayName("Should deserialize disabled state from null or empty map")
    void testEmptyMapHandling() {
        MaintenanceState state = MaintenanceState.deserialize(null);
        assertFalse(state.enabled());
        assertEquals(1, state.schemaVersion());

        MaintenanceState state2 = MaintenanceState.deserialize(Map.of());
        assertFalse(state2.enabled());
    }
}
