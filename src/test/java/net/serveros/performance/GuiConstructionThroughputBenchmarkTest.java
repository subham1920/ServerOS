package net.serveros.performance;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Benchmarks 1,000 GUI constructions measuring button creation, MiniMessage placeholder rendering, and slot layout binding.
 */
public class GuiConstructionThroughputBenchmarkTest {

    private static final int ITERATIONS = 1_000;

    @Test
    @DisplayName("[BENCHMARK] 1,000 GUI Constructions (PlayerHubGui & WarpsGui layout)")
    public void testGuiConstructionThroughput() {
        MiniMessage mm = MiniMessage.miniMessage();

        ItemStack border = mock(ItemStack.class);
        when(border.getType()).thenReturn(Material.GRAY_STAINED_GLASS_PANE);

        ItemStack homesItem = mock(ItemStack.class);
        when(homesItem.getType()).thenReturn(Material.RED_BED);

        ItemStack warpsItem = mock(ItemStack.class);
        when(warpsItem.getType()).thenReturn(Material.ENDER_PEARL);

        ItemStack spawnItem = mock(ItemStack.class);
        when(spawnItem.getType()).thenReturn(Material.COMPASS);

        // Warmup
        for (int i = 0; i < 100; i++) {
            buildSimulatedHubGui(mm, border, homesItem, warpsItem, spawnItem);
        }

        List<Long> latenciesNanos = new ArrayList<>(ITERATIONS);
        long startNanos = System.nanoTime();

        for (int i = 0; i < ITERATIONS; i++) {
            long opStart = System.nanoTime();
            Gui gui = buildSimulatedHubGui(mm, border, homesItem, warpsItem, spawnItem);
            assertNotNull(gui);
            assertEquals(54, gui.getSize());
            latenciesNanos.add(System.nanoTime() - opStart);
        }

        long totalNanos = System.nanoTime() - startNanos;
        double durationSeconds = totalNanos / 1_000_000_000.0;
        double throughputOpsPerSec = ITERATIONS / durationSeconds;

        latenciesNanos.sort(Long::compareTo);
        double avgMs = (latenciesNanos.stream().mapToDouble(n -> n).sum() / ITERATIONS) / 1_000_000.0;
        double p50Ms = latenciesNanos.get((int) (ITERATIONS * 0.50)) / 1_000_000.0;
        double p95Ms = latenciesNanos.get((int) (ITERATIONS * 0.95)) / 1_000_000.0;
        double p99Ms = latenciesNanos.get((int) (ITERATIONS * 0.99)) / 1_000_000.0;
        double maxMs = latenciesNanos.get(ITERATIONS - 1) / 1_000_000.0;

        System.out.println("================================================================================");
        System.out.println("GUI CONSTRUCTION & RENDERING BENCHMARK (1,000 INVENTORIES)");
        System.out.println("================================================================================");
        System.out.printf("Total GUIs Built:      %d%n", ITERATIONS);
        System.out.printf("Total Duration:        %.4f seconds%n", durationSeconds);
        System.out.printf("Throughput:            %.1f GUIs/sec%n", throughputOpsPerSec);
        System.out.printf("Avg Latency:           %.4f ms%n", avgMs);
        System.out.printf("p50 Latency:           %.4f ms%n", p50Ms);
        System.out.printf("p95 Latency:           %.4f ms%n", p95Ms);
        System.out.printf("p99 Latency:           %.4f ms%n", p99Ms);
        System.out.printf("Max Latency:           %.4f ms%n", maxMs);
        System.out.println("================================================================================\n");

        assertTrue(avgMs < 1.0, "Average GUI construction latency must remain under 1.0ms (was " + avgMs + "ms)");
        assertTrue(throughputOpsPerSec > 1_000.0, "GUI construction throughput must exceed 1,000 GUIs/sec");
    }

    private Gui buildSimulatedHubGui(MiniMessage mm, ItemStack border, ItemStack homesItem, ItemStack warpsItem, ItemStack spawnItem) {
        Gui gui = new Gui(mm.deserialize("<gradient:#3498db:#2ecc71><bold>Server Hub</bold></gradient>"), 6);

        // Fill border
        for (int i = 0; i < 9; i++) gui.setButton(i, new GuiButton(border, e -> {}));
        for (int i = 45; i < 54; i++) gui.setButton(i, new GuiButton(border, e -> {}));

        // Homes button
        gui.setButton(20, new GuiButton(homesItem, e -> {}));

        // Warps button
        gui.setButton(22, new GuiButton(warpsItem, e -> {}));

        // Spawn button
        gui.setButton(24, new GuiButton(spawnItem, e -> {}));

        return gui;
    }
}
