package net.serveros.modules.tablist.integration;

import net.serveros.modules.tablist.listener.TablistPlayerListener;
import net.serveros.modules.tablist.listener.TablistWorldListener;
import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.mockito.Mockito.*;

class TablistPlayerLifecycleTest {

    private TablistService tablistService;
    private Player player;
    private UUID uuid;

    @BeforeEach
    void setUp() {
        this.tablistService = Mockito.mock(TablistService.class);
        this.player = Mockito.mock(Player.class);
        this.uuid = UUID.randomUUID();
        when(player.getUniqueId()).thenReturn(uuid);
    }

    @Test
    @DisplayName("Join listener should trigger updatePlayer and updateAllHeaderFooter")
    void testJoinEvent() {
        TablistPlayerListener listener = new TablistPlayerListener(tablistService);
        PlayerJoinEvent event = new PlayerJoinEvent(player, (net.kyori.adventure.text.Component) null);

        listener.onPlayerJoin(event);

        verify(tablistService).updatePlayer(player);
        verify(tablistService).updateAllHeaderFooter();
    }

    @Test
    @DisplayName("Quit listener should invalidate player and refresh header/footer for remaining players")
    void testQuitEvent() {
        TablistPlayerListener listener = new TablistPlayerListener(tablistService);
        PlayerQuitEvent event = new PlayerQuitEvent(player, net.kyori.adventure.text.Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED);

        listener.onPlayerQuit(event);

        verify(tablistService).invalidatePlayer(uuid);
        verify(tablistService).updateAllHeaderFooter();
    }

    @Test
    @DisplayName("World change listener should refresh world placeholders for the player")
    void testWorldChangeEvent() {
        TablistWorldListener listener = new TablistWorldListener(tablistService);
        PlayerChangedWorldEvent event = new PlayerChangedWorldEvent(player, null);

        listener.onWorldChange(event);

        verify(tablistService).updatePlayer(player);
    }
}
