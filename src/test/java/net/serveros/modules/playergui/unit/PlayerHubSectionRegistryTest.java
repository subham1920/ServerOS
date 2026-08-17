package net.serveros.modules.playergui.unit;

import net.serveros.modules.playergui.model.PlayerHubSection;
import net.serveros.modules.playergui.service.PlayerHubSectionRegistry;
import org.bukkit.Material;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PlayerHubSectionRegistryTest {

    private PlayerHubSectionRegistry registry;

    @BeforeEach
    void setUp() {
        this.registry = new PlayerHubSectionRegistry();
    }

    @Test
    @DisplayName("Should register, retrieve, and unregister sections case-insensitively")
    void testSectionRegistration() {
        PlayerHubSection section = new PlayerHubSection(
                "custom-shop",
                18,
                Material.EMERALD,
                "<green>Server Shop</green>",
                List.of("Click to browse shop items"),
                "serveros.shop.use",
                null,
                ctx -> {}
        );

        registry.registerSection(section);

        assertTrue(registry.getSection("custom-shop").isPresent());
        assertTrue(registry.getSection("CUSTOM-SHOP").isPresent());
        assertEquals(1, registry.getAllSections().size());

        registry.unregisterSection("CUSTOM-SHOP");
        assertTrue(registry.getSection("custom-shop").isEmpty());
        assertEquals(0, registry.getAllSections().size());
    }

    @Test
    @DisplayName("Should clear all sections")
    void testClear() {
        PlayerHubSection section1 = new PlayerHubSection("sec1", 0, Material.APPLE, "Sec 1", List.of(), null, null, ctx -> {});
        PlayerHubSection section2 = new PlayerHubSection("sec2", 1, Material.BREAD, "Sec 2", List.of(), null, null, ctx -> {});

        registry.registerSection(section1);
        registry.registerSection(section2);
        assertEquals(2, registry.getAllSections().size());

        registry.clear();
        assertEquals(0, registry.getAllSections().size());
    }
}
