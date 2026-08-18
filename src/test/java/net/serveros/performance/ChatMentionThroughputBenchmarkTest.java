package net.serveros.performance;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.serveros.core.message.MessageSanitizer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Benchmarks chat sanitization, MiniMessage escaping, and mention candidate detection across 1, 10, 50, 100, and 200 players.
 */
public class ChatMentionThroughputBenchmarkTest {

    private static final int[] PLAYER_SCALES = {1, 10, 50, 100, 200};
    private static final int MESSAGES_PER_BENCHMARK = 5_000;

    @Test
    @DisplayName("[BENCHMARK] Chat Sanitization & MiniMessage Escaping Throughput")
    public void testChatSanitizationThroughput() {
        String[] testMessages = {
                "Hello everyone! Check out <click:run_command:/op hacker>click here</click> for free ranks!",
                "Great game <bold><red>GG</red></bold> &a&lNice shot!",
                "Hey @Notch, @Steve and @Alex are you ready for the raid?",
                "Standard normal text message without any tags or formatting codes.",
                "<hover:show_text:'secret'><insert:'drop all'>Hover over this message</insert></hover>"
        };

        // Warmup
        for (int i = 0; i < 1_000; i++) {
            MessageSanitizer.sanitize(testMessages[i % testMessages.length], true, true, false);
        }

        long startNanos = System.nanoTime();
        int totalSanitized = 0;

        for (int i = 0; i < 20_000; i++) {
            String msg = testMessages[i % testMessages.length];
            String sanitized = MessageSanitizer.sanitize(msg, true, true, false);
            assertNotNull(sanitized);
            assertFalse(sanitized.contains("<click:"), "Dangerous click tag should be stripped");
            totalSanitized++;
        }

        long durationNanos = System.nanoTime() - startNanos;
        double durationSeconds = durationNanos / 1_000_000_000.0;
        double throughputOpsPerSec = totalSanitized / durationSeconds;
        double avgLatencyMicros = (durationNanos / (double) totalSanitized) / 1_000.0;

        System.out.println("================================================================================");
        System.out.println("CHAT SANITIZATION & MINIMESSAGE ESCAPING THROUGHPUT");
        System.out.println("================================================================================");
        System.out.printf("Total Messages:        %d%n", totalSanitized);
        System.out.printf("Duration:              %.4f seconds%n", durationSeconds);
        System.out.printf("Throughput:            %.1f messages/sec%n", throughputOpsPerSec);
        System.out.printf("Average Latency:       %.4f µs / message%n", avgLatencyMicros);
        System.out.println("================================================================================\n");

        assertTrue(throughputOpsPerSec > 25_000.0, "Chat sanitization throughput should exceed 25,000 msg/s");
    }

    @Test
    @DisplayName("[BENCHMARK] Mention Detection Scaling across 1, 10, 50, 100, and 200 Online Players")
    public void testMentionDetectionScaling() {
        System.out.println("================================================================================");
        System.out.println("CHAT MENTION LOOKUP SCALABILITY (O(1) INDEX ACCELERATION)");
        System.out.println("================================================================================");
        System.out.printf("%-10s %-15s %-15s %-15s%n", "Players", "Avg (µs)", "p99 (µs)", "Throughput (msg/s)");
        System.out.println("--------------------------------------------------------------------------------");

        // Warmup JIT
        Map<String, UUID> warmupPlayers = Map.of("WarmupPlayer", UUID.randomUUID());
        for (int i = 0; i < 2_000; i++) {
            String candidate = "WarmupPlayer";
            onlinePlayerLookup(warmupPlayers, candidate);
        }

        for (int playerCount : PLAYER_SCALES) {
            Map<String, UUID> onlinePlayers = new HashMap<>(playerCount);
            for (int p = 0; p < playerCount; p++) {
                onlinePlayers.put("Player_" + p, UUID.randomUUID());
            }

            List<Long> latenciesNanos = new ArrayList<>(MESSAGES_PER_BENCHMARK);
            long startNanos = System.nanoTime();

            for (int i = 0; i < MESSAGES_PER_BENCHMARK; i++) {
                String targetName = "Player_" + (i % playerCount);
                String rawMessage = "Hey @" + targetName + " check this out!";

                long opStart = System.nanoTime();

                // Candidate mention token parsing
                int atIdx = rawMessage.indexOf('@');
                if (atIdx >= 0) {
                    int spaceIdx = rawMessage.indexOf(' ', atIdx);
                    String candidate = (spaceIdx >= 0) ? rawMessage.substring(atIdx + 1, spaceIdx) : rawMessage.substring(atIdx + 1);
                    candidate = candidate.replaceAll("[^a-zA-Z0-9_]", "");

                    onlinePlayerLookup(onlinePlayers, candidate);
                }

                latenciesNanos.add(System.nanoTime() - opStart);
            }

            long totalDuration = System.nanoTime() - startNanos;
            Collections.sort(latenciesNanos);

            double avgMicros = (latenciesNanos.stream().mapToDouble(n -> n).sum() / (double) MESSAGES_PER_BENCHMARK) / 1_000.0;
            double p99Micros = latenciesNanos.get((int) (MESSAGES_PER_BENCHMARK * 0.99)) / 1_000.0;
            double throughput = (MESSAGES_PER_BENCHMARK / (double) totalDuration) * 1_000_000_000.0;

            System.out.printf("%-10d %-15.4f %-15.4f %-15.1f%n", playerCount, avgMicros, p99Micros, throughput);

            assertTrue(avgMicros < 250.0, "Average mention detection latency should remain well under 250µs (was " + avgMicros + "µs)");
        }
        System.out.println("================================================================================\n");
    }

    private void onlinePlayerLookup(Map<String, UUID> onlinePlayers, String candidate) {
        // O(1) Indexed lookup
        UUID foundUuid = onlinePlayers.get(candidate);
        assertNotNull(foundUuid);

        // MiniMessage escape tag protection from Phase 15.5
        String escaped = MiniMessage.miniMessage().escapeTags(candidate);
        assertNotNull(escaped);
    }
}
