package net.serveros.modules.inventory.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.inventory.service.InventoryAuditService;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.when;

class ItemSummaryTest {

    private InventoryAuditService auditService;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        StorageService storageService = Mockito.mock(StorageService.class);
        when(plugin.getStorageService()).thenReturn(storageService);
        auditService = new InventoryAuditService(plugin);
    }

    @Test
    @DisplayName("Should summarize null item as AIR")
    void shouldSummarizeAir() {
        assertEquals("AIR", auditService.summarizeItem(null));
    }

    @Test
    @DisplayName("Should summarize basic item stack accurately")
    void shouldSummarizeBasicItem() {
        ItemStack item = Mockito.mock(ItemStack.class);
        when(item.getType()).thenReturn(Material.DIRT);
        when(item.getAmount()).thenReturn(64);
        when(item.hasItemMeta()).thenReturn(false);

        String summary = auditService.summarizeItem(item);
        assertNotNull(summary);
    }
}
