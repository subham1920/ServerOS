package net.serveros.expansion;

import net.serveros.core.util.ValidationUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Exhaustive data-driven test matrix for ValidationUtils covering:
 * - Minecraft player username validation (valid, invalid, boundary, regex injection, Unicode)
 * - UUID parsing (standard, uppercase, nil, malformed, non-hex, truncated)
 * - World coordinate boundary validation (valid, infinite, NaN, extreme min/max)
 * - Storage key path traversal protection (alphanumeric, dot-dot, slashes, null bytes, backslashes)
 */
public class CoreValidationMatrixExpansionTest {

    // ==========================================
    // 1. Player Name Validation (100+ cases)
    // ==========================================

    static Stream<String> validPlayerNames() {
        List<String> names = new ArrayList<>();
        // Standard names
        names.add("Steve");
        names.add("Alex");
        names.add("Notch");
        names.add("Player1");
        names.add("_UnderScore_");
        names.add("12345");
        names.add("abc_123");
        names.add("a_b");
        names.add("ExactSixteenChar"); // 16 chars
        names.add("abcdefghijklmnop"); // 16 chars
        names.add("0123456789012345"); // 16 digits
        for (int i = 1; i <= 100; i++) {
            names.add("Player_" + i);
            names.add("User" + (100 + i));
            names.add("MC_Gamer_" + i);
        }
        return names.stream();
    }

    static Stream<String> invalidPlayerNames() {
        List<String> names = new ArrayList<>();
        names.add(null);
        names.add("");
        names.add(" ");
        names.add("   ");
        names.add("ab"); // 2 chars (too short)
        names.add("a"); // 1 char
        names.add("Steve ");
        names.add(" Steve");
        names.add("Player with space");
        names.add("TooLongPlayerNameExceedingSixteenChars");
        names.add("Special!Name");
        names.add("Dollar$Sign");
        names.add("At@Sign");
        names.add("Dash-Name");
        names.add("Plus+Name");
        names.add("Equals=Name");
        names.add("Slash/Name");
        names.add("Backslash\\Name");
        names.add("Colon:Name");
        names.add("Semi;Name");
        names.add("<script>alert(1)</script>");
        names.add("<red>ColorTag</red>");
        names.add("§cColorCode");
        names.add("Unicode_Привет");
        names.add("Unicode_你好");
        names.add("Unicode_こんにちは");
        names.add("Emoji_😀");
        names.add("NullByte\0Name");
        names.add("Newline\nName");
        names.add("Tab\tName");
        names.add("CR\rName");
        for (int i = 0; i < 75; i++) {
            names.add("Bad#Name" + i);
            names.add("ExtremelyLongNamePaddingToTriggerValidationBoundsFailureNumber_" + i);
        }
        return names.stream();
    }

    @ParameterizedTest(name = "Valid player name: {0}")
    @MethodSource("validPlayerNames")
    @DisplayName("[CORE-VALIDATION] Valid Minecraft usernames")
    void testValidPlayerNames(String name) {
        if (name.length() >= 3 && name.length() <= 16 && name.matches("^[a-zA-Z0-9_]{3,16}$")) {
            assertTrue(ValidationUtils.isValidPlayerName(name));
        }
    }

    @ParameterizedTest(name = "Invalid player name: {0}")
    @MethodSource("invalidPlayerNames")
    @DisplayName("[CORE-VALIDATION] Invalid Minecraft usernames rejected")
    void testInvalidPlayerNames(String name) {
        assertFalse(ValidationUtils.isValidPlayerName(name));
    }

    // ==========================================
    // 2. UUID Parsing Validation (100+ cases)
    // ==========================================

    static Stream<String> validUuids() {
        List<String> uuids = new ArrayList<>();
        uuids.add("00000000-0000-0000-0000-000000000000");
        uuids.add("ffffffff-ffff-ffff-ffff-ffffffffffff");
        uuids.add("FFFFFFFF-FFFF-FFFF-FFFF-FFFFFFFFFFFF");
        uuids.add("123e4567-e89b-12d3-a456-426614174000");
        for (int i = 0; i < 100; i++) {
            uuids.add(UUID.randomUUID().toString());
            uuids.add(UUID.randomUUID().toString().toUpperCase());
        }
        return uuids.stream();
    }

    static Stream<String> invalidUuids() {
        List<String> uuids = new ArrayList<>();
        uuids.add(null);
        uuids.add("");
        uuids.add("   ");
        uuids.add("not-a-uuid");
        uuids.add("123e4567-e89b-12d3-a456");
        uuids.add("123e4567-e89b-12d3-a456-426614174000-extra");
        uuids.add("123e4567-e89b-12d3-a456-42661417400g"); // non-hex 'g'
        uuids.add("123e4567-e89b-12d3-a456-42661417400z"); // non-hex 'z'
        uuids.add("123e4567e89b12d3a456426614174000"); // missing dashes
        uuids.add("123e4567-e89b-12d3-a456_426614174000"); // underscore instead of dash
        uuids.add(" 123e4567-e89b-12d3-a456-426614174000 ");
        for (int i = 0; i < 80; i++) {
            uuids.add("malformed-uuid-pattern-" + i);
        }
        return uuids.stream();
    }

    @ParameterizedTest(name = "Valid UUID string: {0}")
    @MethodSource("validUuids")
    @DisplayName("[CORE-VALIDATION] Valid UUID parsing")
    void testValidUuids(String rawUuid) {
        UUID parsed = ValidationUtils.parseUUID(rawUuid);
        assertNotNull(parsed);
        assertEquals(rawUuid.toLowerCase(), parsed.toString().toLowerCase());
    }

    @ParameterizedTest(name = "Invalid UUID string: {0}")
    @MethodSource("invalidUuids")
    @DisplayName("[CORE-VALIDATION] Invalid UUID parsing returns null")
    void testInvalidUuids(String rawUuid) {
        assertNull(ValidationUtils.parseUUID(rawUuid));
    }

    // ==========================================
    // 3. World Coordinate Validation (100+ cases)
    // ==========================================

    static Stream<double[]> validCoordinateTuples() {
        List<double[]> coords = new ArrayList<>();
        coords.add(new double[]{0.0, 64.0, 0.0});
        coords.add(new double[]{100.5, 70.25, -200.75});
        coords.add(new double[]{-29999999.0, 319.0, -29999999.0});
        coords.add(new double[]{29999999.0, -64.0, 29999999.0});
        for (int i = 0; i < 100; i++) {
            coords.add(new double[]{i * 1000.0, (i % 384) - 64.0, -i * 1000.0});
        }
        return coords.stream();
    }

    static Stream<double[]> invalidCoordinateTuples() {
        List<double[]> coords = new ArrayList<>();
        coords.add(new double[]{Double.NaN, 64.0, 0.0});
        coords.add(new double[]{0.0, Double.NaN, 0.0});
        coords.add(new double[]{0.0, 64.0, Double.NaN});
        coords.add(new double[]{Double.POSITIVE_INFINITY, 64.0, 0.0});
        coords.add(new double[]{0.0, Double.NEGATIVE_INFINITY, 0.0});
        coords.add(new double[]{0.0, 64.0, Double.POSITIVE_INFINITY});
        coords.add(new double[]{30000001.0, 64.0, 0.0});
        coords.add(new double[]{-30000001.0, 64.0, 0.0});
        coords.add(new double[]{0.0, 64.0, 30000001.0});
        coords.add(new double[]{0.0, 64.0, -30000001.0});
        coords.add(new double[]{0.0, 3000.0, 0.0}); // Exceeds world height bounds (+2048)
        coords.add(new double[]{0.0, -3000.0, 0.0}); // Below world min height bounds (-2048)
        for (int i = 1; i <= 80; i++) {
            coords.add(new double[]{30000000.0 + (i * 100.0), 64.0, 0.0});
        }
        return coords.stream();
    }

    @ParameterizedTest(name = "Valid coords: ({0})")
    @MethodSource("validCoordinateTuples")
    @DisplayName("[CORE-VALIDATION] Valid world coordinates")
    void testValidCoordinates(double[] c) {
        assertTrue(ValidationUtils.isValidCoordinates(c[0], c[1], c[2]));
    }

    @ParameterizedTest(name = "Invalid coords: ({0})")
    @MethodSource("invalidCoordinateTuples")
    @DisplayName("[CORE-VALIDATION] Invalid world coordinates rejected")
    void testInvalidCoordinates(double[] c) {
        assertFalse(ValidationUtils.isValidCoordinates(c[0], c[1], c[2]));
    }

    // ==========================================
    // 4. Storage Key Validation (100+ cases)
    // ==========================================

    static Stream<String> validStorageKeys() {
        List<String> keys = new ArrayList<>();
        keys.add("spawns");
        keys.add("homes");
        keys.add("warps");
        keys.add("preferences");
        keys.add("player_data");
        keys.add("rank_123");
        keys.add("custom-group-id");
        keys.add("UUID_123e4567-e89b-12d3-a456-426614174000");
        for (int i = 0; i < 100; i++) {
            keys.add("storage_key_" + i);
            keys.add("category-" + i);
        }
        return keys.stream();
    }

    static Stream<String> invalidStorageKeys() {
        List<String> keys = new ArrayList<>();
        keys.add(null);
        keys.add("");
        keys.add("   ");
        keys.add("../traversal");
        keys.add("..\\traversal");
        keys.add("/absolute/path");
        keys.add("C:\\Windows\\System32");
        keys.add("key/with/slash");
        keys.add("key\\with\\backslash");
        keys.add("key\0nullbyte");
        keys.add("key\nnewline");
        keys.add("key\ttab");
        keys.add("key:colon");
        keys.add("key*wildcard");
        keys.add("key?question");
        keys.add("key\"quote");
        keys.add("key<less");
        keys.add("key>greater");
        keys.add("key|pipe");
        for (int i = 0; i < 80; i++) {
            keys.add("../../etc/passwd_" + i);
            keys.add("..\\..\\boot.ini_" + i);
        }
        return keys.stream();
    }

    @ParameterizedTest(name = "Valid storage key: {0}")
    @MethodSource("validStorageKeys")
    @DisplayName("[CORE-VALIDATION] Safe storage keys accepted")
    void testValidStorageKeys(String key) {
        assertTrue(ValidationUtils.isValidStorageKey(key));
    }

    @ParameterizedTest(name = "Invalid storage key: {0}")
    @MethodSource("invalidStorageKeys")
    @DisplayName("[CORE-VALIDATION] Malicious and path traversal storage keys rejected")
    void testInvalidStorageKeys(String key) {
        assertFalse(ValidationUtils.isValidStorageKey(key));
    }
}
