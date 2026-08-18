package net.serveros.performance;

import net.serveros.core.storage.provider.JsonStorageProvider;
import net.serveros.core.storage.provider.YamlStorageProvider;
import net.serveros.core.util.ValidationUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.util.*;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Benchmarks asynchronous YAML & JSON persistence throughput, path validation latency, and concurrent batching.
 */
public class StorageBatchingThroughputBenchmarkTest {

    private static final int BATCH_SIZE = 500;

    @Test
    @DisplayName("[BENCHMARK] Async Storage Load/Save Throughput & Path Validation")
    public void testStoragePersistenceThroughput(@TempDir File tempDir) {
        YamlStorageProvider yamlProvider = new YamlStorageProvider(tempDir);
        yamlProvider.init().join();

        Map<String, Object> sampleData = Map.of(
                "name", "TestPlayer",
                "first-join", 1700000000000L,
                "last-seen", 1700001000000L,
                "ip", "192.168.1.100",
                "play-time", 3600000L,
                "balance", 1250.50,
                "homes", Map.of(
                        "home", Map.of("x", 100.5, "y", 64.0, "z", -200.5, "world", "world"),
                        "farm", Map.of("x", 500.0, "y", 70.0, "z", 300.0, "world", "world")
                )
        );

        List<CompletableFuture<Void>> saveFutures = new ArrayList<>(BATCH_SIZE);
        long saveStartNanos = System.nanoTime();

        for (int i = 0; i < BATCH_SIZE; i++) {
            String key = "player_" + i;
            // Validate key
            assertTrue(ValidationUtils.isValidStorageKey(key));
            saveFutures.add(yamlProvider.saveData("profiles", key, sampleData));
        }

        CompletableFuture.allOf(saveFutures.toArray(new CompletableFuture[0])).join();
        long saveDurationNanos = System.nanoTime() - saveStartNanos;

        // Verify read throughput
        List<CompletableFuture<Optional<Map<String, Object>>>> loadFutures = new ArrayList<>(BATCH_SIZE);
        long loadStartNanos = System.nanoTime();

        for (int i = 0; i < BATCH_SIZE; i++) {
            String key = "player_" + i;
            loadFutures.add(yamlProvider.loadData("profiles", key));
        }

        CompletableFuture.allOf(loadFutures.toArray(new CompletableFuture[0])).join();
        long loadDurationNanos = System.nanoTime() - loadStartNanos;

        yamlProvider.close().join();

        double saveSeconds = saveDurationNanos / 1_000_000_000.0;
        double loadSeconds = loadDurationNanos / 1_000_000_000.0;

        double saveThroughput = BATCH_SIZE / saveSeconds;
        double loadThroughput = BATCH_SIZE / loadSeconds;

        double avgSaveMs = (saveDurationNanos / (double) BATCH_SIZE) / 1_000_000.0;
        double avgLoadMs = (loadDurationNanos / (double) BATCH_SIZE) / 1_000_000.0;

        System.out.println("================================================================================");
        System.out.println("PERSISTENCE & STORAGE BATCHING BENCHMARK (500 FILES)");
        System.out.println("================================================================================");
        System.out.printf("Save Operations:       %d files%n", BATCH_SIZE);
        System.out.printf("Save Duration:         %.4f seconds (Avg: %.4f ms/file)%n", saveSeconds, avgSaveMs);
        System.out.printf("Save Throughput:       %.1f files/sec%n", saveThroughput);
        System.out.println("--------------------------------------------------------------------------------");
        System.out.printf("Load Operations:       %d files%n", BATCH_SIZE);
        System.out.printf("Load Duration:         %.4f seconds (Avg: %.4f ms/file)%n", loadSeconds, avgLoadMs);
        System.out.printf("Load Throughput:       %.1f files/sec%n", loadThroughput);
        System.out.println("================================================================================\n");

        assertTrue(avgSaveMs < 10.0, "Average async file save latency should remain under 10.0ms (was " + avgSaveMs + "ms)");
        assertTrue(avgLoadMs < 10.0, "Average async file load latency should remain under 10.0ms (was " + avgLoadMs + "ms)");
    }
}
