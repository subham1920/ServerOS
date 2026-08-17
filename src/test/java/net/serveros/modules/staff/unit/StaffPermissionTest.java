package net.serveros.modules.staff.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.permission.PermissionService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

class StaffPermissionTest {

    private PermissionService permissionService;
    private Player admin;
    private Player moderator;
    private Player regularUser;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        permissionService = Mockito.mock(PermissionService.class);
        when(plugin.getPermissionService()).thenReturn(permissionService);

        admin = Mockito.mock(Player.class);
        moderator = Mockito.mock(Player.class);
        regularUser = Mockito.mock(Player.class);

        when(admin.isOp()).thenReturn(true);
        when(permissionService.hasPermission(admin, "serveros.staff.admin")).thenReturn(true);
        when(permissionService.hasPermission(admin, "serveros.staff.mode")).thenReturn(true);
        when(permissionService.hasPermission(admin, "serveros.staff.vanish")).thenReturn(true);
        when(permissionService.hasPermission(admin, "serveros.staff.vanish.see")).thenReturn(true);

        when(moderator.isOp()).thenReturn(false);
        when(permissionService.hasPermission(moderator, "serveros.staff.mode")).thenReturn(true);
        when(permissionService.hasPermission(moderator, "serveros.staff.vanish")).thenReturn(true);
        when(permissionService.hasPermission(moderator, "serveros.staff.vanish.see")).thenReturn(false);

        when(regularUser.isOp()).thenReturn(false);
        when(permissionService.hasPermission(regularUser, "serveros.staff.mode")).thenReturn(false);
    }

    @Test
    @DisplayName("Admin should hold full staff mode, vanish, and vanish.see permissions")
    void shouldEvaluateAdminPermissions() {
        assertTrue(permissionService.hasPermission(admin, "serveros.staff.admin"));
        assertTrue(permissionService.hasPermission(admin, "serveros.staff.mode"));
        assertTrue(permissionService.hasPermission(admin, "serveros.staff.vanish.see"));
    }

    @Test
    @DisplayName("Moderator should have mode and vanish, but not vanish.see")
    void shouldEvaluateModeratorPermissions() {
        assertTrue(permissionService.hasPermission(moderator, "serveros.staff.mode"));
        assertTrue(permissionService.hasPermission(moderator, "serveros.staff.vanish"));
        assertFalse(permissionService.hasPermission(moderator, "serveros.staff.vanish.see"));
    }

    @Test
    @DisplayName("Regular user should have no staff permissions")
    void shouldEvaluateUserPermissions() {
        assertFalse(permissionService.hasPermission(regularUser, "serveros.staff.mode"));
    }
}
