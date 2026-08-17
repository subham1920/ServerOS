package net.serveros.modules.inventory.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.inventory.listener.InventoryJoinListener;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.inventory.service.SessionTokenService;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class PlayerJoinTransitionTest {

    private InventoryService inventoryService;
    private InventorySyncService syncService;
    private SessionTokenService sessionTokenService;
    private InventoryJoinListener joinListener;
    private Player player;

    @BeforeEach
    void setUp() {
        inventoryService = Mockito.mock(InventoryService.class);
        syncService = Mockito.mock(InventorySyncService.class);
        sessionTokenService = new SessionTokenService();

        joinListener = new InventoryJoinListener(inventoryService, syncService, sessionTokenService);

        player = Mockito.mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("JoiningPlayer");
        when(player.isOnline()).thenReturn(true);
    }

    @Test
    @DisplayName("Should increment session token and process pending updates on player join")
    void shouldHandleJoinTransition() {
        UUID uuid = player.getUniqueId();
        assertEquals(1, sessionTokenService.getSessionVersion(uuid));

        PlayerJoinEvent event = new PlayerJoinEvent(player, (net.kyori.adventure.text.Component) null);
        joinListener.onPlayerJoin(event);

        assertEquals(2, sessionTokenService.getSessionVersion(uuid));
        verify(inventoryService, times(1)).processPendingUpdatesOnJoin(player);
    }
}
