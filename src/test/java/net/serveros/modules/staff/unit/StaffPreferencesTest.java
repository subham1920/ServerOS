package net.serveros.modules.staff.unit;

import net.serveros.modules.staff.model.StaffPreferences;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StaffPreferencesTest {

    @Test
    @DisplayName("Should serialize and deserialize StaffPreferences correctly")
    void shouldSerializeAndDeserializePreferences() {
        UUID staffUuid = UUID.randomUUID();
        StaffPreferences prefs = new StaffPreferences(
                staffUuid,
                false,
                true,
                false,
                true,
                false,
                true,
                false,
                true
        );

        Map<String, Object> map = prefs.serialize();
        assertNotNull(map);
        assertEquals(staffUuid.toString(), map.get("staffUuid"));

        StaffPreferences deserialized = StaffPreferences.deserialize(map);
        assertNotNull(deserialized);
        assertEquals(staffUuid, deserialized.staffUuid());
        assertFalse(deserialized.autoVanishOnEntry());
        assertTrue(deserialized.joinNotifications());
        assertFalse(deserialized.quitNotifications());
        assertTrue(deserialized.punishmentNotifications());
        assertFalse(deserialized.freezeNotifications());
        assertTrue(deserialized.vanishNotifications());
        assertFalse(deserialized.silentChests());
        assertTrue(deserialized.teleportBypassWarmup());
    }

    @Test
    @DisplayName("Should provide sensible defaults")
    void shouldProvideDefaults() {
        UUID staffUuid = UUID.randomUUID();
        StaffPreferences def = StaffPreferences.defaults(staffUuid);
        assertNotNull(def);
        assertEquals(staffUuid, def.staffUuid());
        assertTrue(def.autoVanishOnEntry());
        assertTrue(def.joinNotifications());
        assertTrue(def.silentChests());
    }
}
