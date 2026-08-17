package net.serveros.modules.staff.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageService;
import net.serveros.modules.staff.service.SpectateService;
import org.bukkit.GameMode;
import org.bukkit.Location;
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

class SpectateSubsystemTest {

    private SpectateService spectateService;
    private Player staff;
    private Player target;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        MessageService messageService = Mockito.mock(MessageService.class);
        when(plugin.getMessageService()).thenReturn(messageService);

        staff = Mockito.mock(Player.class);
        target = Mockito.mock(Player.class);

        when(staff.getUniqueId()).thenReturn(UUID.randomUUID());
        when(target.getUniqueId()).thenReturn(UUID.randomUUID());
        when(staff.getLocation()).thenReturn(new Location(null, 10, 64, 10));
        when(staff.getGameMode()).thenReturn(GameMode.SURVIVAL);

        spectateService = new SpectateService(plugin);
    }

    @Test
    @DisplayName("Should start and stop spectating smoothly")
    void shouldStartAndStopSpectating() {
        boolean started = spectateService.startSpectating(staff, target);
        assertTrue(started);
        assertTrue(spectateService.isSpectating(staff.getUniqueId()));

        verify(staff).setGameMode(GameMode.SPECTATOR);
        verify(staff).setSpectatorTarget(target);

        spectateService.stopSpectating(staff);
        assertFalse(spectateService.isSpectating(staff.getUniqueId()));
        verify(staff).setSpectatorTarget(null);
    }
}
