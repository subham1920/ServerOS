package net.serveros.storage;

import net.serveros.core.storage.provider.YamlStorageProvider;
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

class YamlStorageProviderTest {

    @TempDir
    Path tempDir;

    private YamlStorageProvider provider;

    @BeforeEach
    void setUp() {
        provider = new YamlStorageProvider(tempDir.toFile());
        provider.init().join();
    }

    @AfterEach
    void tearDown() {
        provider.close().join();
    }

    @Test
    @DisplayName("Should persist and load YAML data asynchronously")
    void testSaveAndLoad() {
        Map<String, Object> data = new HashMap<>();
        data.put("name", "SpawnHome");
        data.put("x", 100.5);
        data.put("y", 64.0);
        data.put("z", -200.5);
        data.put("world", "world");

        provider.saveData("homes", "player_1", data).join();

        Optional<Map<String, Object>> loaded = provider.loadData("homes", "player_1").join();
        assertThat(loaded).isPresent();
        assertThat(loaded.get().get("name")).isEqualTo("SpawnHome");
        assertThat(((Number) loaded.get().get("x")).doubleValue()).isEqualTo(100.5);
        assertThat(provider.hasData("homes", "player_1").join()).isTrue();
    }

    @Test
    @DisplayName("Should list and delete keys correctly")
    void testListAndDelete() {
        provider.saveData("warps", "hub", Map.of("x", 0.0)).join();
        provider.saveData("warps", "pvp", Map.of("x", 100.0)).join();

        List<String> keys = provider.listKeys("warps").join();
        assertThat(keys).containsExactlyInAnyOrder("hub", "pvp");

        boolean deleted = provider.deleteData("warps", "hub").join();
        assertThat(deleted).isTrue();

        List<String> afterDelete = provider.listKeys("warps").join();
        assertThat(afterDelete).containsExactly("pvp");
    }

    @Test
    @DisplayName("Should block path traversal attempts")
    void testPathTraversalProtection() {
        assertThatThrownBy(() -> provider.saveData("homes", "../evil", Map.of("data", "bad")).join())
                .isInstanceOf(CompletionException.class)
                .hasRootCauseInstanceOf(IllegalArgumentException.class);

        assertThat(provider.loadData("../secret", "test").join()).isEmpty();
    }
}
