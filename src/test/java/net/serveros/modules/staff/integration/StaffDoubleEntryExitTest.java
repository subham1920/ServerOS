package net.serveros.modules.staff.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.staff.model.StaffModeState;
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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class StaffDoubleEntryExitTest {

    private StaffModeService staffModeService;
    private Player staffPlayer;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        MessageService messageService = Mockito.mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        StaffInventoryService inventoryService = Mockito.mock(StaffInventoryService.class);
        VanishService vanishService = Mockito.mock(VanishService.class);
        SpectateService spectateService = Mockito.mock(SpectateService.class);
        StaffChatService staffChatService = Mockito.mock(StaffChatService.class);
        StaffNotificationService notificationService = Mockito.mock(StaffNotificationService.class);
        StaffRecoveryService recoveryService = Mockito.mock(StaffRecoveryService.class);

        when(recoveryService.persistSession(any())).thenReturn(CompletableFuture.completedFuture(null));
        when(recoveryService.deleteSession(any())).thenReturn(CompletableFuture.completedFuture(null));

        staffPlayer = Mockito.mock(Player.class);
        PlayerInventory inventory = Mockito.mock(PlayerInventory.class);
        UUID uuid = UUID.randomUUID();

        when(staffPlayer.getUniqueId()).thenReturn(uuid);
        when(staffPlayer.getName()).thenReturn("TestStaff");
        when(staffPlayer.isOnline()).thenReturn(true);
        when(staffPlayer.getInventory()).thenReturn(inventory);
        when(staffPlayer.getLocation()).thenReturn(new Location(null, 0, 64, 0));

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
    @DisplayName("Should prevent double-entry when already enabled")
    void shouldPreventDoubleEntry() {
        boolean firstEntry = staffModeService.enterStaffMode(staffPlayer).join();
        assertTrue(firstEntry);
        assertTrue(staffModeService.isInStaffMode(staffPlayer));

        // Second entry must be rejected
        boolean secondEntry = staffModeService.enterStaffMode(staffPlayer).join();
        assertFalse(secondEntry);
    }

    @Test
    @DisplayName("Should prevent exit when already disabled")
    void shouldPreventExitWhenDisabled() {
        assertFalse(staffModeService.isInStaffMode(staffPlayer));

        boolean exitResult = staffModeService.exitStaffMode(staffPlayer).join();
        assertFalse(exitResult);
    }
}
