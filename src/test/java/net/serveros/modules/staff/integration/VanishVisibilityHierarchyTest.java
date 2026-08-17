package net.serveros.modules.staff.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class VanishVisibilityHierarchyTest {

    private ServerOSPlugin plugin;
    private Server server;
    private StaffAuthorityService authorityService;
    private VanishService vanishService;

    private Player vanishedStaff;
    private Player seniorViewer;
    private Player juniorViewer;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        server = Mockito.mock(Server.class);
        MessageService messageService = Mockito.mock(MessageService.class);
        when(plugin.getServer()).thenReturn(server);
        when(plugin.getMessageService()).thenReturn(messageService);

        authorityService = Mockito.mock(StaffAuthorityService.class);

        vanishedStaff = Mockito.mock(Player.class);
        seniorViewer = Mockito.mock(Player.class);
        juniorViewer = Mockito.mock(Player.class);

        when(vanishedStaff.getUniqueId()).thenReturn(UUID.randomUUID());
        when(seniorViewer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(juniorViewer.getUniqueId()).thenReturn(UUID.randomUUID());

        when(authorityService.getAuthority(vanishedStaff)).thenReturn(50);
        when(authorityService.getAuthority(seniorViewer)).thenReturn(100);
        when(authorityService.getAuthority(juniorViewer)).thenReturn(0);

        when(seniorViewer.hasPermission("serveros.staff.vanish.see")).thenReturn(true);
        when(juniorViewer.hasPermission("serveros.staff.vanish.see")).thenReturn(false);

        when(server.getOnlinePlayers()).thenAnswer(inv -> List.of(vanishedStaff, seniorViewer, juniorViewer));

        vanishService = new VanishService(plugin, authorityService);
    }

    @Test
    @DisplayName("Should hide vanished staff from junior viewer and show to senior viewer")
    void shouldFilterVisibilityByHierarchy() {
        vanishService.setVanished(vanishedStaff, true);

        assertTrue(vanishService.isVanished(vanishedStaff));
        verify(seniorViewer, times(1)).showPlayer(eq(plugin), eq(vanishedStaff));
        verify(juniorViewer, times(1)).hidePlayer(eq(plugin), eq(vanishedStaff));
    }
}
