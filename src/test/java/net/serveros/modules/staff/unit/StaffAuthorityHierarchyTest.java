package net.serveros.modules.staff.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class StaffAuthorityHierarchyTest {

    private StaffAuthorityService authorityService;
    private VanishService vanishService;
    private Player seniorAdmin;
    private Player moderator;
    private Player regularPlayer;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        authorityService = Mockito.mock(StaffAuthorityService.class);

        seniorAdmin = Mockito.mock(Player.class);
        moderator = Mockito.mock(Player.class);
        regularPlayer = Mockito.mock(Player.class);

        when(authorityService.getAuthority(seniorAdmin)).thenReturn(100);
        when(authorityService.getAuthority(moderator)).thenReturn(50);
        when(authorityService.getAuthority(regularPlayer)).thenReturn(0);

        when(seniorAdmin.hasPermission("serveros.staff.vanish.see")).thenReturn(true);
        when(moderator.hasPermission("serveros.staff.vanish.see")).thenReturn(true);
        when(regularPlayer.hasPermission("serveros.staff.vanish.see")).thenReturn(false);

        vanishService = new VanishService(plugin, authorityService);
    }

    @Test
    @DisplayName("Senior admin (authority 100) should see vanished moderator (authority 50)")
    void seniorAdminShouldSeeModerator() {
        assertTrue(vanishService.canSeeVanished(seniorAdmin, 50));
    }

    @Test
    @DisplayName("Moderator (authority 50) with vanish.see should see another moderator (authority 50)")
    void moderatorShouldSeeEqualModerator() {
        assertTrue(vanishService.canSeeVanished(moderator, 50));
    }

    @Test
    @DisplayName("Moderator (authority 50) should NOT see vanished senior admin (authority 100)")
    void moderatorShouldNotSeeSeniorAdmin() {
        assertFalse(vanishService.canSeeVanished(moderator, 100));
    }

    @Test
    @DisplayName("Regular player should not see any vanished staff")
    void regularPlayerShouldNotSeeStaff() {
        assertFalse(vanishService.canSeeVanished(regularPlayer, 50));
        assertFalse(vanishService.canSeeVanished(regularPlayer, 0));
    }
}
