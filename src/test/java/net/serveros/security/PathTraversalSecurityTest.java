package net.serveros.security;

import net.serveros.core.storage.provider.JsonStorageProvider;
import net.serveros.core.storage.provider.YamlStorageProvider;
import net.serveros.core.util.ValidationUtils;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Adversarial Path Traversal and Storage Key Escaping Security Tests.
 * Verification Class: [AUTOMATED] & [INTEGRATION]
 */
class PathTraversalSecurityTest {

    @TempDir
    File tempDir;

    private YamlStorageProvider yamlProvider;
    private JsonStorageProvider jsonProvider;

    @BeforeEach
    void setUp() {
        yamlProvider = new YamlStorageProvider(tempDir);
        jsonProvider = new JsonStorageProvider(tempDir);
    }

    @Test
    @DisplayName("[AUTOMATED] ValidationUtils.isValidStorageKey rejects all path traversal patterns")
    void testValidationUtilsStorageKeyRejections() {
        assertFalse(ValidationUtils.isValidStorageKey("../hacked"));
        assertFalse(ValidationUtils.isValidStorageKey("..\\hacked"));
        assertFalse(ValidationUtils.isValidStorageKey("/etc/passwd"));
        assertFalse(ValidationUtils.isValidStorageKey("C:\\Windows\\System32"));
        assertFalse(ValidationUtils.isValidStorageKey("player/../../secret"));
        assertFalse(ValidationUtils.isValidStorageKey("player\0nullbyte"));
        assertFalse(ValidationUtils.isValidStorageKey(""));
        assertFalse(ValidationUtils.isValidStorageKey(null));

        assertTrue(ValidationUtils.isValidStorageKey("valid_player_uuid_12345"));
        assertTrue(ValidationUtils.isValidStorageKey("home.base"));
    }

    @Test
    @DisplayName("[INTEGRATION] YamlStorageProvider blocks path traversal in save and load operations")
    void testYamlStoragePathTraversalBlocked() {
        assertThrows(Exception.class, () ->
                yamlProvider.saveData("category", "../outside_key", Map.of("key", "val")).get()
        );

        assertThrows(Exception.class, () ->
                yamlProvider.saveData("../outside_category", "valid_key", Map.of("key", "val")).get()
        );

        // loadData safely fails closed with empty result
        Optional<Map<String, Object>> result = yamlProvider.loadData("category", "../outside_key").join();
        assertTrue(result.isEmpty());
    }

    @Test
    @DisplayName("[INTEGRATION] JsonStorageProvider blocks path traversal in save and load operations")
    void testJsonStoragePathTraversalBlocked() {
        assertThrows(Exception.class, () ->
                jsonProvider.saveData("category", "../outside_key", Map.of("key", "val")).get()
        );

        assertThrows(Exception.class, () ->
                jsonProvider.saveData("../outside_category", "valid_key", Map.of("key", "val")).get()
        );

        // loadData safely fails closed with empty result
        Optional<Map<String, Object>> result = jsonProvider.loadData("category", "../outside_key").join();
        assertTrue(result.isEmpty());
    }
}
