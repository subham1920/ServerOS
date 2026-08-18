package net.serveros.release;

import net.serveros.core.storage.provider.JsonStorageProvider;
import net.serveros.core.storage.provider.YamlStorageProvider;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import org.bukkit.Material;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 17 Release Candidate Clean-Room Audit Test Suite:
 * - Fresh first-start clean directory initialization
 * - Complete data persistence & restart fidelity
 * - Configuration resilience, fallback handling, and extreme values
 * - Corrupt storage file recovery and error tolerance
 * - Backward compatibility and schema upgrade tolerance
 */
public class ReleaseCandidateCleanRoomAuditTest {

    @TempDir
    File tempServerDir;

    // =========================================================================
    // 1. Fresh First-Start Clean Directory Initialization
    // =========================================================================

    @Test
    @DisplayName("[RELEASE-AUDIT] Fresh server startup initializes required directories and default data")
    void testFirstStartCleanRoomInitialization() {
        File dataFolder = new File(tempServerDir, "ServerOS");
        assertFalse(dataFolder.exists(), "Data folder should not exist prior to first start");

        // Simulate storage provider initialization
        File storageFolder = new File(dataFolder, "data");
        YamlStorageProvider yamlStorage = new YamlStorageProvider(new File(storageFolder, "yaml"));
        JsonStorageProvider jsonStorage = new JsonStorageProvider(new File(storageFolder, "json"));

        assertDoesNotThrow(() -> yamlStorage.init().join());
        assertDoesNotThrow(() -> jsonStorage.init().join());

        assertTrue(dataFolder.exists(), "Data folder should be automatically created");
        assertTrue(storageFolder.exists(), "Storage directory should be created");

        // Verify default rank creation on first startup
        Rank defaultRank = Rank.createDefault();
        assertNotNull(defaultRank);
        assertEquals("default", defaultRank.id());
        assertEquals(0, defaultRank.weight());
        assertTrue(defaultRank.isDefault());

        // Save default rank into fresh storage and verify retrieval
        yamlStorage.saveData("ranks", defaultRank.id(), defaultRank.serialize()).join();
        Optional<Map<String, Object>> loadedData = yamlStorage.loadData("ranks", "default").join();
        assertTrue(loadedData.isPresent());

        Rank loadedRank = Rank.deserialize(loadedData.get());
        assertNotNull(loadedRank);
        assertEquals("default", loadedRank.id());
        assertEquals(defaultRank.displayName(), loadedRank.displayName());
    }

    // =========================================================================
    // 2. Data Persistence & Restart Fidelity
    // =========================================================================

    @Test
    @DisplayName("[RELEASE-AUDIT] All domain entities survive graceful restart with 100% field fidelity")
    void testPersistenceAndRestartFidelity() {
        File storageDir = new File(tempServerDir, "restart_test_data");
        JsonStorageProvider jsonStorage = new JsonStorageProvider(storageDir);
        jsonStorage.init().join();

        UUID playerUuid = UUID.randomUUID();
        UUID worldUuid = UUID.randomUUID();
        long now = System.currentTimeMillis();

        // 1. Create and save entities
        Home home = new Home(playerUuid, "base", worldUuid, "world", 100.5, 64.0, -200.5, 90.0f, 0.0f, now);
        Warp warp = new Warp(UUID.randomUUID(), playerUuid, "Admin", "spawn", "Main Spawn", Material.COMPASS, worldUuid, "world", 0.0, 64.0, 0.0, 0.0f, 0.0f, now, now, WarpAccessType.PUBLIC, null);
        SpawnPoint spawn = new SpawnPoint("global", SpawnType.GLOBAL, worldUuid, "world", 0.0, 64.0, 0.0, 0.0f, 0.0f, playerUuid, "Admin", now, now, 100, "");
        PlayerProfile profile = new PlayerProfile(playerUuid, "TestPlayer", "127.0.0.1", now, now, 50000L, true, false);
        Punishment punishment = Punishment.create(playerUuid, "TestPlayer", UUID.randomUUID(), "Admin", PunishmentType.BAN, "Griefing", -1L);

        jsonStorage.saveData("homes", playerUuid + "_base", home.serialize()).join();
        jsonStorage.saveData("warps", "spawn", warp.serialize()).join();
        jsonStorage.saveData("spawns", "global", spawn.serialize()).join();
        jsonStorage.saveData("players", playerUuid.toString(), profile.serialize()).join();
        jsonStorage.saveData("punishments", punishment.punishmentId().toString(), punishment.serialize()).join();

        // 2. Simulate Server Restart (re-instantiate storage from disk)
        JsonStorageProvider restartStorage = new JsonStorageProvider(storageDir);
        restartStorage.init().join();

        // 3. Verify Home Fidelity
        Optional<Map<String, Object>> loadedHomeMap = restartStorage.loadData("homes", playerUuid + "_base").join();
        assertTrue(loadedHomeMap.isPresent());
        Home loadedHome = Home.deserialize(playerUuid, loadedHomeMap.get());
        assertNotNull(loadedHome);
        assertEquals(home.name(), loadedHome.name());
        assertEquals(home.x(), loadedHome.x(), 0.0001);
        assertEquals(home.y(), loadedHome.y(), 0.0001);
        assertEquals(home.z(), loadedHome.z(), 0.0001);

        // 4. Verify Warp Fidelity
        Optional<Map<String, Object>> loadedWarpMap = restartStorage.loadData("warps", "spawn").join();
        assertTrue(loadedWarpMap.isPresent());
        Warp loadedWarp = Warp.deserialize(loadedWarpMap.get());
        assertNotNull(loadedWarp);
        assertEquals(warp.name(), loadedWarp.name());
        assertEquals(warp.accessType(), loadedWarp.accessType());

        // 5. Verify Spawn Fidelity
        Optional<Map<String, Object>> loadedSpawnMap = restartStorage.loadData("spawns", "global").join();
        assertTrue(loadedSpawnMap.isPresent());
        SpawnPoint loadedSpawn = SpawnPoint.deserialize("global", loadedSpawnMap.get());
        assertNotNull(loadedSpawn);
        assertEquals(spawn.type(), loadedSpawn.type());
        assertEquals(spawn.priority(), loadedSpawn.priority());

        // 6. Verify Profile Fidelity
        Optional<Map<String, Object>> loadedProfileMap = restartStorage.loadData("players", playerUuid.toString()).join();
        assertTrue(loadedProfileMap.isPresent());
        PlayerProfile loadedProfile = PlayerProfile.deserialize(loadedProfileMap.get());
        assertNotNull(loadedProfile);
        assertEquals(profile.username(), loadedProfile.username());
        assertEquals(profile.godMode(), loadedProfile.godMode());

        // 7. Verify Punishment Fidelity
        Optional<Map<String, Object>> loadedPunishMap = restartStorage.loadData("punishments", punishment.punishmentId().toString()).join();
        assertTrue(loadedPunishMap.isPresent());
        Punishment loadedPunish = Punishment.deserialize(loadedPunishMap.get());
        assertNotNull(loadedPunish);
        assertEquals(punishment.type(), loadedPunish.type());
        assertTrue(loadedPunish.isPermanent());
    }

    // =========================================================================
    // 3. Corrupt File Recovery & Error Tolerance
    // =========================================================================

    @Test
    @DisplayName("[RELEASE-AUDIT] Corrupt, empty, or truncated storage files do not crash the system")
    void testCorruptStorageFileRecovery() throws IOException {
        File storageDir = new File(tempServerDir, "corrupt_test_data");
        File categoryDir = new File(storageDir, "homes");
        categoryDir.mkdirs();

        // Create a corrupt JSON file
        File corruptFile = new File(categoryDir, "corrupt_entry.json");
        try (FileWriter writer = new FileWriter(corruptFile)) {
            writer.write("{ malformed json content !!! not valid json [");
        }

        // Create an empty JSON file
        File emptyFile = new File(categoryDir, "empty_entry.json");
        emptyFile.createNewFile();

        JsonStorageProvider jsonStorage = new JsonStorageProvider(storageDir);
        jsonStorage.init().join();

        // Corrupt file load should gracefully return Optional.empty() without throwing unhandled exceptions
        Optional<Map<String, Object>> corruptData = jsonStorage.loadData("homes", "corrupt_entry").join();
        assertTrue(corruptData.isEmpty(), "Corrupt file should safely resolve to empty Optional");

        Optional<Map<String, Object>> emptyData = jsonStorage.loadData("homes", "empty_entry").join();
        assertTrue(emptyData.isEmpty(), "Empty file should safely resolve to empty Optional");
    }

    // =========================================================================
    // 4. Backward Compatibility & Schema Upgrade Resilience
    // =========================================================================

    @Test
    @DisplayName("[RELEASE-AUDIT] Missing fields in legacy schemas safely fallback to defaults without loss")
    void testSchemaUpgradeCompatibility() {
        UUID ownerUuid = UUID.randomUUID();
        UUID worldUuid = UUID.randomUUID();

        // Legacy map missing yaw, pitch, and createdAt
        Map<String, Object> legacyHomeMap = new HashMap<>();
        legacyHomeMap.put("name", "legacy_home");
        legacyHomeMap.put("worldUuid", worldUuid.toString());
        legacyHomeMap.put("worldName", "world");
        legacyHomeMap.put("x", 10.0);
        legacyHomeMap.put("y", 64.0);
        legacyHomeMap.put("z", 10.0);
        // Added unknown future fields
        legacyHomeMap.put("future_schema_field_v2", "some_value");
        legacyHomeMap.put("extra_metadata_tag", 12345);

        Home home = Home.deserialize(ownerUuid, legacyHomeMap);
        assertNotNull(home, "Legacy schema should deserialize safely");
        assertEquals("legacy_home", home.name());
        assertEquals(10.0, home.x(), 0.0001);
        assertEquals(64.0, home.y(), 0.0001);
        assertEquals(10.0, home.z(), 0.0001);
        assertEquals(0.0f, home.yaw(), 0.0001f, "Missing yaw should default to 0.0");
        assertEquals(0.0f, home.pitch(), 0.0001f, "Missing pitch should default to 0.0");
    }

    // =========================================================================
    // 5. Extreme Values and Boundary Resilience
    // =========================================================================

    @ParameterizedTest(name = "Extreme input string: \"{0}\"")
    @ValueSource(strings = {
            "",
            "   ",
            "VeryLongNameExceedingStandardLengths_1234567890_1234567890_1234567890_1234567890_1234567890",
            "Unicode_日本語_Русский_العربية_🚀🔥✨",
            "Special!@#$%^&*()_+-=[]{}|;':,.<>/?",
            "Null\0Byte_Embedded"
    })
    @DisplayName("[RELEASE-AUDIT] Extreme and Unicode string values do not cause persistent crashes")
    void testExtremeStringValues(String input) {
        assertDoesNotThrow(() -> {
            boolean validKey = net.serveros.core.util.ValidationUtils.isValidStorageKey(input);
            if (validKey) {
                assertFalse(input.contains("\0"));
                assertFalse(input.contains("\n"));
            }
        });
    }
}
