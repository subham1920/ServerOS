package net.serveros.modules.players.integration;

import net.serveros.core.storage.provider.YamlStorageProvider;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ExecutionException;

import static org.junit.jupiter.api.Assertions.*;

class PunishmentStorageTest {

    @TempDir
    Path tempDir;

    private YamlStorageProvider storageProvider;

    @BeforeEach
    void setUp() throws ExecutionException, InterruptedException {
        storageProvider = new YamlStorageProvider(tempDir.toFile());
        storageProvider.init().get();
    }

    @AfterEach
    void tearDown() throws ExecutionException, InterruptedException {
        storageProvider.close().get();
    }

    @Test
    @DisplayName("Should persist, read, and delete punishment files in YAML storage accurately")
    void shouldPersistAndReadPunishments() throws Exception {
        UUID targetUuid = UUID.randomUUID();
        Punishment p1 = Punishment.create(targetUuid, "TargetUser", null, "Console", PunishmentType.TEMP_BAN, "Griefing", 3600000L);
        Punishment p2 = Punishment.create(targetUuid, "TargetUser", null, "Console", PunishmentType.WARN, "Caps", -1L);

        Map<String, Object> root = new HashMap<>();
        Map<String, Object> map = new HashMap<>();
        map.put(p1.punishmentId().toString(), p1.serialize());
        map.put(p2.punishmentId().toString(), p2.serialize());
        root.put("punishments", map);

        // Save
        storageProvider.saveData("punishments", targetUuid.toString(), root).get();

        // Check key listed
        List<String> keys = storageProvider.listKeys("punishments").get();
        assertTrue(keys.contains(targetUuid.toString()));

        // Load
        Optional<Map<String, Object>> loaded = storageProvider.loadData("punishments", targetUuid.toString()).get();
        assertTrue(loaded.isPresent());
        Object innerObj = loaded.get().get("punishments");
        assertTrue(innerObj instanceof Map<?, ?>);
        Map<?, ?> innerMap = (Map<?, ?>) innerObj;
        assertEquals(2, innerMap.size());

        // Delete
        boolean deleted = storageProvider.deleteData("punishments", targetUuid.toString()).get();
        assertTrue(deleted);
        assertFalse(storageProvider.hasData("punishments", targetUuid.toString()).get());
    }
}
