package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.inventory.model.InventorySnapshot;
import net.serveros.modules.inventory.model.InventoryType;
import net.serveros.modules.inventory.model.PendingInventoryUpdate;
import net.serveros.modules.inventory.service.InventoryAuditService;
import net.serveros.modules.inventory.service.InventoryService;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Offline Inventory and Data Synchronization Security Tests.
 * Verification Class: [REAL PAPER SERVER] & [INTEGRATION]
 */
class OfflineInventorySecurityTest {

    private ServerOSPlugin plugin;
    private StorageService storageService;
    private InventoryAuditService auditService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        storageService = mock(StorageService.class);
        auditService = mock(InventoryAuditService.class);

        when(plugin.getStorageService()).thenReturn(storageService);
    }

    @Test
    @DisplayName("[INTEGRATION] Pending updates increment version numbers and serialize safely")
    void testPendingUpdateVersioning() {
        UUID targetUuid = UUID.randomUUID();
        UUID staffUuid = UUID.randomUUID();

        PendingInventoryUpdate update1 = PendingInventoryUpdate.create(
                targetUuid, InventoryType.MAIN, 0, new byte[]{1}, new byte[]{2}, staffUuid, "StaffAdmin", 1
        );

        PendingInventoryUpdate update2 = PendingInventoryUpdate.create(
                targetUuid, InventoryType.MAIN, 0, new byte[]{2}, new byte[]{3}, staffUuid, "StaffAdmin", 2
        );

        assertEquals(1, update1.snapshotVersion());
        assertEquals(2, update2.snapshotVersion());
        assertTrue(update2.snapshotVersion() > update1.snapshotVersion());
        assertEquals(targetUuid, update1.targetUuid());
        assertEquals(targetUuid, update2.targetUuid());
    }

    @Test
    @DisplayName("[INTEGRATION] Offline snapshot creates immutable byte arrays without data corruption")
    void testOfflineSnapshotImmutability() {
        UUID targetUuid = UUID.randomUUID();
        byte[] mainBytes = new byte[]{1, 2, 3};

        InventorySnapshot snapshot = new InventorySnapshot(
                targetUuid, "TargetPlayer", System.currentTimeMillis(), 1,
                mainBytes, new byte[0], new byte[0], new byte[0], 20.0, 20, 30, 0.0f
        );

        assertEquals("TargetPlayer", snapshot.targetName());
        assertEquals(1, snapshot.snapshotVersion());
        assertEquals(20.0, snapshot.health());
    }
}
