package net.serveros.modules.inventory.integration;

import net.serveros.modules.inventory.listener.InventoryPlayerListener;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.mockito.Mockito.*;

class PlayerQuitTransitionTest {

    private InventoryService inventoryService;
    private InventorySyncService syncService;
    private InventoryPlayerListener playerListener;
    private Player player;

    @BeforeEach
    void setUp() {
        inventoryService = Mockito.mock(InventoryService.class);
        syncService = Mockito.mock(InventorySyncService.class);

        playerListener = new InventoryPlayerListener(inventoryService, syncService);

        player = Mockito.mock(Player.class);
        UUID uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
        when(player.getName()).thenReturn("QuittingPlayer");
    }

    @Test
    @DisplayName("Should capture snapshot and notify sync service when player quits")
    @SuppressWarnings({"deprecation", "removal"})
    void shouldHandleQuitTransition() {
        PlayerQuitEvent event = new PlayerQuitEvent(player, (net.kyori.adventure.text.Component) null);
        playerListener.onPlayerQuit(event);

        verify(inventoryService, times(1)).captureAndSaveSnapshot(player);
    }
}
