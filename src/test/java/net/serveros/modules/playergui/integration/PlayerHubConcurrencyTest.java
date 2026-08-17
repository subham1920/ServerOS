package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.playergui.model.PlayerHubSection;
import net.serveros.modules.playergui.service.PlayerHubSectionRegistry;
import net.serveros.modules.playergui.service.PlayerPreferencesFacadeService;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class PlayerHubConcurrencyTest {

    private ServerOSPlugin plugin;
    private PlayerHubSectionRegistry sectionRegistry;
    private PlayerPreferencesFacadeService facade;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        ModuleManager moduleManager = Mockito.mock(ModuleManager.class);
        when(plugin.getModuleManager()).thenReturn(moduleManager);
        this.sectionRegistry = new PlayerHubSectionRegistry();
        this.facade = new PlayerPreferencesFacadeService(plugin);
    }

    @Test
    @DisplayName("Should handle 50 concurrent threads mutating section registry and preferences facade safely")
    void testConcurrentAccess() throws InterruptedException {
        int threadCount = 50;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            final int index = i;
            executor.submit(() -> {
                try {
                    String id = "section_" + index;
                    PlayerHubSection section = new PlayerHubSection(
                            id,
                            index % 45,
                            Material.DIAMOND,
                            "Custom Section " + index,
                            List.of("Description " + index),
                            null,
                            null,
                            ctx -> {}
                    );
                    sectionRegistry.registerSection(section);
                    sectionRegistry.getSection(id);
                    sectionRegistry.getAllSections();

                    Player player = Mockito.mock(Player.class);
                    when(player.getUniqueId()).thenReturn(UUID.randomUUID());
                    facade.isScoreboardEnabled(player);
                    facade.isTpaEnabled(player);
                    facade.isMentionsSoundEnabled(player);
                } finally {
                    latch.countDown();
                }
            });
        }

        boolean completed = latch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        assertEquals(threadCount, sectionRegistry.getAllSections().size());
    }
}
