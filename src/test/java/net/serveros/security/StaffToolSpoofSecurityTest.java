package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.staff.service.StaffInventoryService;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Staff Tool Spoofing and Persistent Data Container Security Tests.
 * Verification Class: [INTEGRATION] & [AUTOMATED]
 */
class StaffToolSpoofSecurityTest {

    private ServerOSPlugin plugin;
    private StaffInventoryService inventoryService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        when(plugin.getName()).thenReturn("ServerOS");
        inventoryService = new StaffInventoryService(plugin);
    }

    @Test
    @DisplayName("[AUTOMATED] Normal items without ServerOS PDC tags are not recognized as staff tools")
    void testNormalItemNotRecognizedAsTool() {
        ItemStack item = mock(ItemStack.class);
        ItemMeta meta = mock(ItemMeta.class);
        when(item.getItemMeta()).thenReturn(meta);

        assertFalse(inventoryService.isStaffTool(item));
    }

    @Test
    @DisplayName("[AUTOMATED] Null or AIR items safely return false without throwing NPE")
    void testNullOrAirItemSafe() {
        assertFalse(inventoryService.isStaffTool(null));

        ItemStack airItem = mock(ItemStack.class);
        when(airItem.getType()).thenReturn(org.bukkit.Material.AIR);
        assertFalse(inventoryService.isStaffTool(airItem));
    }
}
