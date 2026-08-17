package net.serveros.modules.playergui.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.gui.Gui;
import net.serveros.core.gui.GuiListener;
import net.serveros.core.module.ModuleManager;
import net.serveros.modules.inventory.InventoryModule;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.staff.StaffModule;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PlayerHubGuiSecurityTest {

    private ServerOSPlugin plugin;
    private Player player;
    private PlayerHubIntegrationService integrationService;
    private GuiListener guiListener;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.player = Mockito.mock(Player.class);
        UUID playerUuid = UUID.randomUUID();

        when(player.getUniqueId()).thenReturn(playerUuid);
        when(player.getName()).thenReturn("NormalPlayer");

        ModuleManager moduleManager = Mockito.mock(ModuleManager.class);
        PlayerManagementModule playerMgmt = Mockito.mock(PlayerManagementModule.class);
        StaffModule staffMod = Mockito.mock(StaffModule.class);
        InventoryModule invMod = Mockito.mock(InventoryModule.class);

        when(playerMgmt.getState()).thenReturn(net.serveros.api.module.ModuleState.ENABLED);
        when(staffMod.getState()).thenReturn(net.serveros.api.module.ModuleState.ENABLED);
        when(invMod.getState()).thenReturn(net.serveros.api.module.ModuleState.ENABLED);

        PlayerProfileService profileService = Mockito.mock(PlayerProfileService.class);
        PlayerProfile profile = new PlayerProfile(
                playerUuid,
                "NormalPlayer",
                "192.168.1.100", // Private IP
                System.currentTimeMillis() - 100000L,
                System.currentTimeMillis(),
                3600000L,
                false,
                false
        );
        when(profileService.getCachedProfile(playerUuid)).thenReturn(Optional.of(profile));
        when(playerMgmt.getProfileService()).thenReturn(profileService);

        when(moduleManager.getModule("player-management")).thenReturn(Optional.of(playerMgmt));
        when(moduleManager.getModule("staff")).thenReturn(Optional.of(staffMod));
        when(moduleManager.getModule("inventory")).thenReturn(Optional.of(invMod));
        when(plugin.getModuleManager()).thenReturn(moduleManager);

        this.integrationService = new PlayerHubIntegrationService(plugin);
        this.guiListener = new GuiListener();
    }

    @Test
    @DisplayName("Should strictly sanitize self-facing player stats and NEVER expose private IP or moderation data")
    void testNoAdministrativeLeakage() {
        String playtime = integrationService.getFormattedPlaytime(player);
        assertNotNull(playtime);
        assertFalse(playtime.contains("192.168."), "Integration service must never expose IP address");
        assertFalse(playtime.contains("ban"), "Integration service must never expose ban records");
        assertFalse(playtime.contains("mute"), "Integration service must never expose mute records");
    }

    @Test
    @DisplayName("Should cancel item pickups, hotbar swaps, and shift clicks inside GUI containers")
    void testGuiClickInterception() {
        Gui gui = Mockito.mock(Gui.class);
        when(gui.getSize()).thenReturn(27);

        Inventory topInv = Mockito.mock(Inventory.class);
        when(topInv.getHolder()).thenReturn(gui);

        InventoryView view = Mockito.mock(InventoryView.class);
        when(view.getTopInventory()).thenReturn(topInv);
        when(view.getPlayer()).thenReturn(player);

        InventoryClickEvent clickEvent = new InventoryClickEvent(
                view,
                InventoryType.SlotType.CONTAINER,
                10,
                ClickType.LEFT,
                InventoryAction.PICKUP_ALL
        );

        guiListener.onInventoryClick(clickEvent);
        assertTrue(clickEvent.isCancelled());

        InventoryClickEvent shiftClick = new InventoryClickEvent(
                view,
                InventoryType.SlotType.QUICKBAR,
                30,
                ClickType.SHIFT_LEFT,
                InventoryAction.MOVE_TO_OTHER_INVENTORY
        );

        guiListener.onInventoryClick(shiftClick);
        assertTrue(shiftClick.isCancelled());
    }
}
