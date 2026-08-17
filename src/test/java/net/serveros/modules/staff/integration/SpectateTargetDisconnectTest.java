package net.serveros.modules.staff.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.staff.service.SpectateService;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SpectateTargetDisconnectTest {

    private SpectateService spectateService;
    private Player staff;
    private Player target;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        Server server = Mockito.mock(Server.class);
        MessageService messageService = Mockito.mock(MessageService.class);
        when(plugin.getServer()).thenReturn(server);
        when(plugin.getMessageService()).thenReturn(messageService);

        staff = Mockito.mock(Player.class);
        target = Mockito.mock(Player.class);

        UUID staffUuid = UUID.randomUUID();
        UUID targetUuid = UUID.randomUUID();
        when(staff.getUniqueId()).thenReturn(staffUuid);
        when(target.getUniqueId()).thenReturn(targetUuid);
        when(target.getName()).thenReturn("TargetPlayer");
        when(staff.isOnline()).thenReturn(true);
        when(staff.getLocation()).thenReturn(new Location(null, 10, 64, 10));
        when(staff.getGameMode()).thenReturn(GameMode.SURVIVAL);

        when(server.getPlayer(staffUuid)).thenReturn(staff);

        spectateService = new SpectateService(plugin);
    }

    @Test
    @DisplayName("Should cleanly detach camera when target player disconnects")
    void shouldDetachOnTargetDisconnect() {
        spectateService.startSpectating(staff, target);
        assertTrue(spectateService.isSpectating(staff.getUniqueId()));

        spectateService.handleTargetDisconnect(target);
        assertFalse(spectateService.isSpectating(staff.getUniqueId()));
        verify(staff).setSpectatorTarget(null);
    }
}
