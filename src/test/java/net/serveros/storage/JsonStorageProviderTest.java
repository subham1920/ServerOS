package net.serveros.storage;

import net.serveros.core.storage.provider.JsonStorageProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletionException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JsonStorageProviderTest {

    @TempDir
    Path tempDir;

    private JsonStorageProvider provider;

    @BeforeEach
    void setUp() {
        provider = new JsonStorageProvider(tempDir.toFile());
        provider.init().join();
    }

    @AfterEach
    void tearDown() {
        provider.close().join();
    }

    @Test
    @DisplayName("Should persist and load JSON data asynchronously")
    void testSaveAndLoad() {
        Map<String, Object> data = new HashMap<>();
        data.put("title", "AdminWarp");
        data.put("x", 250.0);
        data.put("y", 70.0);
        data.put("z", -50.0);

        provider.saveData("warps", "admin", data).join();

        Optional<Map<String, Object>> loaded = provider.loadData("warps", "admin").join();
        assertThat(loaded).isPresent();
        assertThat(loaded.get().get("title")).isEqualTo("AdminWarp");
        assertThat(((Number) loaded.get().get("x")).doubleValue()).isEqualTo(250.0);
        assertThat(provider.hasData("warps", "admin").join()).isTrue();
    }

    @Test
    @DisplayName("Should list and delete JSON keys correctly")
    void testListAndDelete() {
        provider.saveData("stats", "p1", Map.of("score", 100)).join();
        provider.saveData("stats", "p2", Map.of("score", 200)).join();

        List<String> keys = provider.listKeys("stats").join();
        assertThat(keys).containsExactlyInAnyOrder("p1", "p2");

        boolean deleted = provider.deleteData("stats", "p1").join();
        assertThat(deleted).isTrue();

        List<String> afterDelete = provider.listKeys("stats").join();
        assertThat(afterDelete).containsExactly("p2");
    }

    @Test
    @DisplayName("Should block path traversal attempts in JSON provider")
    void testPathTraversalProtection() {
        assertThatThrownBy(() -> provider.saveData("stats", "../hack", Map.of("key", "val")).join())
                .isInstanceOf(CompletionException.class)
                .hasRootCauseInstanceOf(IllegalArgumentException.class);

        assertThat(provider.loadData("../secret", "test").join()).isEmpty();
    }
}
