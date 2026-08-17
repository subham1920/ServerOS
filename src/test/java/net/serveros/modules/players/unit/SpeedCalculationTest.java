package net.serveros.modules.players.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.utility.model.SpeedType;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;

class SpeedCalculationTest {

    private PlayerUtilityService utilityService;
    private Player player;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        PlayerProfileService profileService = Mockito.mock(PlayerProfileService.class);
        player = Mockito.mock(Player.class);
        utilityService = new PlayerUtilityService(plugin, profileService);
    }

    @Test
    @DisplayName("Should linearly map speed 1..10 to 0.1..1.0 for walk and fly speed")
    void shouldMapSpeedAccurately() {
        // Walk speed 1 -> 0.1f
        assertTrue(utilityService.setSpeed(player, SpeedType.WALK, 1));
        verify(player).setWalkSpeed(0.1f);

        // Walk speed 5 -> 0.5f
        assertTrue(utilityService.setSpeed(player, SpeedType.WALK, 5));
        verify(player).setWalkSpeed(0.5f);

        // Fly speed 10 -> 1.0f
        assertTrue(utilityService.setSpeed(player, SpeedType.FLY, 10));
        verify(player).setFlySpeed(1.0f);
    }

    @Test
    @DisplayName("Should reject speed values outside 1..10")
    void shouldRejectOutOfBoundsSpeed() {
        assertFalse(utilityService.setSpeed(player, SpeedType.WALK, 0));
        assertFalse(utilityService.setSpeed(player, SpeedType.WALK, -1));
        assertFalse(utilityService.setSpeed(player, SpeedType.FLY, 11));
        assertFalse(utilityService.setSpeed(player, SpeedType.FLY, 100));
    }
}
