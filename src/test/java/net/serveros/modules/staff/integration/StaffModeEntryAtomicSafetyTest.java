package net.serveros.modules.staff.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.staff.model.StaffModeState;
import net.serveros.modules.staff.model.StaffSession;
import net.serveros.modules.staff.service.*;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.PlayerInventory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class StaffModeEntryAtomicSafetyTest {

    private ServerOSPlugin plugin;
    private StaffInventoryService inventoryService;
    private VanishService vanishService;
    private SpectateService spectateService;
    private StaffChatService staffChatService;
    private StaffNotificationService notificationService;
    private StaffRecoveryService recoveryService;
    private StaffModeService staffModeService;

    private Player staffPlayer;
    private PlayerInventory inventory;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        MessageService messageService = Mockito.mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        inventoryService = Mockito.mock(StaffInventoryService.class);
        vanishService = Mockito.mock(VanishService.class);
        spectateService = Mockito.mock(SpectateService.class);
        staffChatService = Mockito.mock(StaffChatService.class);
        notificationService = Mockito.mock(StaffNotificationService.class);
        recoveryService = Mockito.mock(StaffRecoveryService.class);

        staffPlayer = Mockito.mock(Player.class);
        inventory = Mockito.mock(PlayerInventory.class);
        UUID staffUuid = UUID.randomUUID();

        when(staffPlayer.getUniqueId()).thenReturn(staffUuid);
        when(staffPlayer.getName()).thenReturn("TestStaff");
        when(staffPlayer.isOnline()).thenReturn(true);
        when(staffPlayer.getInventory()).thenReturn(inventory);
        when(staffPlayer.getLocation()).thenReturn(new Location(null, 0, 64, 0));

        when(inventoryService.serializeMainInventory(any())).thenReturn(new byte[]{1, 2, 3});
        when(inventoryService.serializeArmor(any())).thenReturn(new byte[]{4, 5});
        when(inventoryService.serializeOffhand(any())).thenReturn(new byte[]{6});

        staffModeService = new StaffModeService(
                plugin,
                inventoryService,
                vanishService,
                spectateService,
                staffChatService,
                notificationService,
                recoveryService,
                null
        );
    }

    @Test
    @DisplayName("Should abort entry and NOT alter inventory if recovery persistence fails")
    void shouldAbortEntryOnPersistenceFailure() {
        // Mock persistence failure
        CompletableFuture<Void> failedFuture = new CompletableFuture<>();
        failedFuture.completeExceptionally(new RuntimeException("Disk full or DB error"));
        when(recoveryService.persistSession(any(StaffSession.class))).thenReturn(failedFuture);

        boolean success = staffModeService.enterStaffMode(staffPlayer).join();

        assertFalse(success);
        assertEquals(StaffModeState.DISABLED, staffModeService.getState(staffPlayer.getUniqueId()));

        // Inventory must NEVER be cleared or equipped with tools on failure
        verify(inventory, never()).clear();
        verify(inventoryService, never()).equipStaffHotbar(any(), any());
    }
}
