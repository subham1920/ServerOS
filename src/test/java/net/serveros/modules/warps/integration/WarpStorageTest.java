package net.serveros.modules.warps.integration;

import net.serveros.core.storage.provider.YamlStorageProvider;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;

class WarpStorageTest {

    @Test
    @DisplayName("Should persist, list, load, and delete warps in YamlStorageProvider")
    void shouldPersistAndLoadWarps(@TempDir Path tempDir) throws ExecutionException, InterruptedException {
        YamlStorageProvider provider = new YamlStorageProvider(tempDir.toFile());

        Warp warp = new Warp(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Subham",
                "Shopping District",
                "Market area",
                Material.EMERALD,
                UUID.randomUUID(),
                "world",
                100.5, 64.0, -200.5, 90.0f, 0.0f,
                System.currentTimeMillis(),
                System.currentTimeMillis(),
                WarpAccessType.PUBLIC,
                null
        );

        // 1. Save warp
        provider.saveData("warps", warp.getNormalizedName(), warp.serialize()).get();

        // 2. List keys
        List<String> keys = provider.listKeys("warps").get();
        assertEquals(1, keys.size());
        assertEquals("shopping district", keys.getFirst());

        // 3. Load warp
        Optional<Map<String, Object>> loadedData = provider.loadData("warps", "shopping district").get();
        assertTrue(loadedData.isPresent());

        Warp loadedWarp = Warp.deserialize(loadedData.get());
        assertNotNull(loadedWarp);
        assertEquals(warp.warpId(), loadedWarp.warpId());
        assertEquals(warp.name(), loadedWarp.name());
        assertEquals(warp.icon(), loadedWarp.icon());

        // 4. Delete warp
        boolean deleted = provider.deleteData("warps", "shopping district").get();
        assertTrue(deleted);
        assertTrue(provider.listKeys("warps").get().isEmpty());
    }
}
