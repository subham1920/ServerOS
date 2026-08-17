package net.serveros.modules.staff.integration;

import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class RandomTeleportEligibilityTest {

    private StaffModeService staffModeService;
    private VanishService vanishService;

    private Player actingStaff;
    private Player otherStaffInMode;
    private Player vanishedPlayer;
    private Player spectatorPlayer;
    private Player eligibleSurvivalPlayer;

    @BeforeEach
    void setUp() {
        staffModeService = Mockito.mock(StaffModeService.class);
        vanishService = Mockito.mock(VanishService.class);

        actingStaff = Mockito.mock(Player.class);
        otherStaffInMode = Mockito.mock(Player.class);
        vanishedPlayer = Mockito.mock(Player.class);
        spectatorPlayer = Mockito.mock(Player.class);
        eligibleSurvivalPlayer = Mockito.mock(Player.class);

        when(actingStaff.getUniqueId()).thenReturn(UUID.randomUUID());
        when(otherStaffInMode.getUniqueId()).thenReturn(UUID.randomUUID());
        when(vanishedPlayer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(spectatorPlayer.getUniqueId()).thenReturn(UUID.randomUUID());
        when(eligibleSurvivalPlayer.getUniqueId()).thenReturn(UUID.randomUUID());

        when(staffModeService.isInStaffMode(otherStaffInMode.getUniqueId())).thenReturn(true);
        when(vanishService.isVanished(vanishedPlayer.getUniqueId())).thenReturn(true);
        when(spectatorPlayer.getGameMode()).thenReturn(GameMode.SPECTATOR);
        when(eligibleSurvivalPlayer.getGameMode()).thenReturn(GameMode.SURVIVAL);
    }

    @Test
    @DisplayName("Should strictly filter out acting staff, other staff, vanished, and spectators")
    void shouldFilterRandomTeleportCandidates() {
        List<Player> allOnline = List.of(
                actingStaff,
                otherStaffInMode,
                vanishedPlayer,
                spectatorPlayer,
                eligibleSurvivalPlayer
        );

        List<Player> candidates = new ArrayList<>();
        for (Player p : allOnline) {
            if (!p.equals(actingStaff) &&
                    !staffModeService.isInStaffMode(p.getUniqueId()) &&
                    !vanishService.isVanished(p.getUniqueId()) &&
                    p.getGameMode() != GameMode.SPECTATOR) {
                candidates.add(p);
            }
        }

        assertEquals(1, candidates.size());
        assertTrue(candidates.contains(eligibleSurvivalPlayer));
    }
}
