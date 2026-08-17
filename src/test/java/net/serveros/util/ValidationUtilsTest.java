package net.serveros.util;

import net.serveros.core.util.ValidationUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ValidationUtilsTest {

    @Test
    @DisplayName("Should validate correct Minecraft player names")
    void testValidPlayerNames() {
        assertThat(ValidationUtils.isValidPlayerName("Subham")).isTrue();
        assertThat(ValidationUtils.isValidPlayerName("Player_123")).isTrue();
        assertThat(ValidationUtils.isValidPlayerName("abc")).isTrue();
        assertThat(ValidationUtils.isValidPlayerName("a_very_long_name")).isTrue(); // 16 chars
    }

    @Test
    @DisplayName("Should reject invalid Minecraft player names")
    void testInvalidPlayerNames() {
        assertThat(ValidationUtils.isValidPlayerName(null)).isFalse();
        assertThat(ValidationUtils.isValidPlayerName("")).isFalse();
        assertThat(ValidationUtils.isValidPlayerName("ab")).isFalse(); // too short (<3)
        assertThat(ValidationUtils.isValidPlayerName("this_name_is_way_too_long_12345")).isFalse(); // too long (>16)
        assertThat(ValidationUtils.isValidPlayerName("player!name")).isFalse();
        assertThat(ValidationUtils.isValidPlayerName("player name")).isFalse();
        assertThat(ValidationUtils.isValidPlayerName("player@name")).isFalse();
    }

    @Test
    @DisplayName("Should validate safe storage keys and reject path traversal attempts")
    void testSafeStorageKeys() {
        assertThat(ValidationUtils.isValidStorageKey("home_1")).isTrue();
        assertThat(ValidationUtils.isValidStorageKey("spawn.world")).isTrue();
        assertThat(ValidationUtils.isValidStorageKey("b7616c87-9241-4e60-910b-23faed9279a0")).isTrue();

        // Path traversal attempts
        assertThat(ValidationUtils.isValidStorageKey(null)).isFalse();
        assertThat(ValidationUtils.isValidStorageKey("")).isFalse();
        assertThat(ValidationUtils.isValidStorageKey("../secret")).isFalse();
        assertThat(ValidationUtils.isValidStorageKey("..\\secret")).isFalse();
        assertThat(ValidationUtils.isValidStorageKey("/etc/passwd")).isFalse();
        assertThat(ValidationUtils.isValidStorageKey("sub/folder")).isFalse();
        assertThat(ValidationUtils.isValidStorageKey("sub\\folder")).isFalse();
        assertThat(ValidationUtils.isValidStorageKey("null\0byte")).isFalse();
    }

    @Test
    @DisplayName("Should parse valid UUIDs and return null for invalid ones")
    void testParseUUID() {
        UUID expected = UUID.randomUUID();
        assertThat(ValidationUtils.parseUUID(expected.toString())).isEqualTo(expected);
        assertThat(ValidationUtils.parseUUID(null)).isNull();
        assertThat(ValidationUtils.parseUUID("")).isNull();
        assertThat(ValidationUtils.parseUUID("invalid-uuid-string")).isNull();
    }

    @Test
    @DisplayName("Should validate world coordinate boundaries")
    void testCoordinates() {
        assertThat(ValidationUtils.isValidCoordinates(0.0, 64.0, 0.0)).isTrue();
        assertThat(ValidationUtils.isValidCoordinates(29_999_999.0, 320.0, -29_999_999.0)).isTrue();

        assertThat(ValidationUtils.isValidCoordinates(Double.NaN, 64.0, 0.0)).isFalse();
        assertThat(ValidationUtils.isValidCoordinates(0.0, Double.POSITIVE_INFINITY, 0.0)).isFalse();
        assertThat(ValidationUtils.isValidCoordinates(30_000_001.0, 64.0, 0.0)).isFalse();
        assertThat(ValidationUtils.isValidCoordinates(0.0, -3000.0, 0.0)).isFalse();
    }
}
