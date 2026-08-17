package net.serveros.modules.spawn.unit;

import net.serveros.core.util.ValidationUtils;
import net.serveros.modules.spawn.model.SpawnPoint;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class SpawnValidationTest {

    @Test
    @DisplayName("Should validate coordinates and reject non-finite or extreme values")
    void shouldValidateCoordinates() {
        assertTrue(ValidationUtils.isValidCoordinates(0.0, 64.0, 0.0));
        assertTrue(ValidationUtils.isValidCoordinates(29999999.0, 319.0, -29999999.0));

        assertFalse(ValidationUtils.isValidCoordinates(Double.NaN, 64.0, 0.0));
        assertFalse(ValidationUtils.isValidCoordinates(0.0, Double.POSITIVE_INFINITY, 0.0));
        assertFalse(ValidationUtils.isValidCoordinates(30000001.0, 64.0, 0.0));
        assertFalse(ValidationUtils.isValidCoordinates(0.0, -3000.0, 0.0));
    }

    @Test
    @DisplayName("Should parse valid UUIDs and return null for invalid strings")
    void shouldValidateUUIDs() {
        UUID valid = UUID.randomUUID();
        assertEquals(valid, ValidationUtils.parseUUID(valid.toString()));

        assertNull(ValidationUtils.parseUUID(null));
        assertNull(ValidationUtils.parseUUID(""));
        assertNull(ValidationUtils.parseUUID("invalid-uuid-string"));
    }

    @Test
    @DisplayName("Should return null when deserializing SpawnPoint with invalid coordinates or missing world")
    void shouldHandleMalformedDeserialization() {
        assertNull(SpawnPoint.deserialize("test", null));

        Map<String, Object> map = new HashMap<>();
        map.put("world-uuid", "not-a-uuid");
        map.put("x", 0.0);
        map.put("y", 64.0);
        map.put("z", 0.0);
        assertNull(SpawnPoint.deserialize("test", map));

        map.put("world-uuid", UUID.randomUUID().toString());
        map.put("x", Double.POSITIVE_INFINITY);
        assertNull(SpawnPoint.deserialize("test", map));
    }
}
