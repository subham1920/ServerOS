package net.serveros.modules.tpa.integration;

import net.serveros.core.storage.provider.YamlStorageProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;

class TpaTogglePersistenceTest {

    @Test
    @DisplayName("Should persist and restore player TPA toggle preferences across server restarts")
    void shouldPersistAndRestoreTogglePreference(@TempDir Path tempDir) throws ExecutionException, InterruptedException {
        YamlStorageProvider provider1 = new YamlStorageProvider(tempDir.toFile());
        UUID playerUuid = UUID.randomUUID();

        // 1. Initially no preference exists
        Optional<Map<String, Object>> initial = provider1.loadData("preferences", playerUuid.toString()).get();
        assertTrue(initial.isEmpty());

        // 2. Player toggles TPA off -> persist { tpa_disabled: true }
        provider1.saveData("preferences", playerUuid.toString(), Map.of("tpa_disabled", true)).get();

        // 3. Verify immediately
        Optional<Map<String, Object>> saved = provider1.loadData("preferences", playerUuid.toString()).get();
        assertTrue(saved.isPresent());
        assertEquals(true, saved.get().get("tpa_disabled"));

        // 4. Simulate server restart: new StorageProvider instance pointing to same directory
        YamlStorageProvider provider2 = new YamlStorageProvider(tempDir.toFile());
        Optional<Map<String, Object>> restored = provider2.loadData("preferences", playerUuid.toString()).get();

        assertTrue(restored.isPresent());
        assertEquals(true, restored.get().get("tpa_disabled"));
    }
}
