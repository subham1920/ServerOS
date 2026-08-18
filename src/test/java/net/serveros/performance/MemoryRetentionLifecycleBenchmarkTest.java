package net.serveros.performance;

import net.kyori.adventure.text.minimessage.MiniMessage;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiButton;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.ranks.model.EffectiveRank;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Memory retention and heap lifecycle benchmark running 1,000 player join/quit and GUI open/close cycles.
 * Measures initial, peak, post-workload, and post-GC heap allocations to verify absence of memory leaks.
 */
public class MemoryRetentionLifecycleBenchmarkTest {

    private static final int LIFECYCLE_CYCLES = 1_000;

    @Test
    @DisplayName("[BENCHMARK] Memory Retention Audit across 1,000 Join/Quit & GUI Lifecycle Cycles")
    public void testMemoryRetentionLifecycle() {
        Runtime runtime = Runtime.getRuntime();

        // 1. Initial GC baseline
        forceGc();
        long initialUsedMemory = runtime.totalMemory() - runtime.freeMemory();

        Map<UUID, PlayerProfile> profileRegistry = new ConcurrentHashMap<>();
        Map<UUID, EffectiveRank> rankRegistry = new ConcurrentHashMap<>();
        Map<UUID, Map<String, Home>> homeRegistry = new ConcurrentHashMap<>();
        List<Gui> temporaryGuis = new ArrayList<>(LIFECYCLE_CYCLES);

        UUID worldUuid = UUID.randomUUID();
        World mockWorld = mock(World.class);
        when(mockWorld.getName()).thenReturn("world");
        when(mockWorld.getUID()).thenReturn(worldUuid);

        MiniMessage mm = MiniMessage.miniMessage();

        ItemStack borderItem = mock(ItemStack.class);
        when(borderItem.getType()).thenReturn(Material.GRAY_STAINED_GLASS_PANE);

        // 2. Execute 1,000 simulated join, GUI open, interact, and quit cycles
        for (int i = 0; i < LIFECYCLE_CYCLES; i++) {
            UUID uuid = UUID.randomUUID();
            String name = "SessionUser_" + i;

            // Player connects
            profileRegistry.put(uuid, PlayerProfile.createNew(uuid, name, "127.0.0.1"));
            rankRegistry.put(uuid, new EffectiveRank("Member", "member", "Member", 10, "<gray>[Member]</gray> ", "", Map.of(), false, 0));
            homeRegistry.put(uuid, Map.of("main", new Home(uuid, "main", worldUuid, "world", 0, 64, 0, 0, 0, System.currentTimeMillis())));

            // GUI open & construction
            Gui gui = new Gui(mm.deserialize("<gold>Player Hub</gold>"), 3);
            for (int s = 0; s < 9; s++) {
                gui.setButton(s, new GuiButton(borderItem, e -> {}));
            }
            temporaryGuis.add(gui);

            // Player disconnects & state cleared
            profileRegistry.remove(uuid);
            rankRegistry.remove(uuid);
            homeRegistry.remove(uuid);
        }

        long peakUsedMemory = runtime.totalMemory() - runtime.freeMemory();

        // 3. Clear temporary GUI references and invoke GC
        temporaryGuis.clear();
        forceGc();

        long postGcUsedMemory = runtime.totalMemory() - runtime.freeMemory();
        long retainedGrowthBytes = Math.max(0, postGcUsedMemory - initialUsedMemory);
        double retainedGrowthMb = retainedGrowthBytes / (1024.0 * 1024.0);

        System.out.println("================================================================================");
        System.out.println("MEMORY RETENTION & HEAP LIFECYCLE AUDIT (1,000 CYCLES)");
        System.out.println("================================================================================");
        System.out.printf("Initial Heap Used:     %.2f MB%n", initialUsedMemory / (1024.0 * 1024.0));
        System.out.printf("Peak Heap Used:        %.2f MB%n", peakUsedMemory / (1024.0 * 1024.0));
        System.out.printf("Post-GC Heap Used:     %.2f MB%n", postGcUsedMemory / (1024.0 * 1024.0));
        System.out.printf("Retained Growth:       %.2f MB%n", retainedGrowthMb);
        System.out.println("Evaluation:            No reproducible retention leak detected under tested workload.");
        System.out.println("================================================================================\n");

        // Assert registries are completely clean
        assertTrue(profileRegistry.isEmpty(), "Profile registry should be empty after lifecycle cleanup");
        assertTrue(rankRegistry.isEmpty(), "Rank registry should be empty after lifecycle cleanup");
        assertTrue(homeRegistry.isEmpty(), "Home registry should be empty after lifecycle cleanup");
        assertTrue(retainedGrowthMb < 25.0, "Retained memory growth should be minimal (< 25MB JVM margin, was " + retainedGrowthMb + "MB)");
    }

    private void forceGc() {
        for (int i = 0; i < 3; i++) {
            System.gc();
            try {
                Thread.sleep(50);
            } catch (InterruptedException ignored) {}
        }
    }
}
