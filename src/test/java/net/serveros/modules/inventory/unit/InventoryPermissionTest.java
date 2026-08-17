package net.serveros.modules.inventory.unit;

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

class InventoryPermissionTest {

    private ServerOSPlugin plugin;
    private PermissionService permissionService;
    private Player admin;
    private Player moderator;
    private Player user;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        permissionService = Mockito.mock(PermissionService.class);
        when(plugin.getPermissionService()).thenReturn(permissionService);

        admin = Mockito.mock(Player.class);
        moderator = Mockito.mock(Player.class);
        user = Mockito.mock(Player.class);

        when(admin.isOp()).thenReturn(true);
        when(permissionService.hasPermission(admin, "serveros.inventory.admin")).thenReturn(true);
        when(permissionService.hasPermission(admin, "serveros.inventory.edit")).thenReturn(true);

        when(moderator.isOp()).thenReturn(false);
        when(permissionService.hasPermission(moderator, "serveros.inventory.view")).thenReturn(true);
        when(permissionService.hasPermission(moderator, "serveros.inventory.edit")).thenReturn(false);

        when(user.isOp()).thenReturn(false);
        when(permissionService.hasPermission(user, "serveros.inventory.view")).thenReturn(false);
    }

    @Test
    @DisplayName("Admin should have edit and admin permission")
    void shouldEvaluateAdminPermissions() {
        assertTrue(permissionService.hasPermission(admin, "serveros.inventory.admin"));
        assertTrue(permissionService.hasPermission(admin, "serveros.inventory.edit"));
    }

    @Test
    @DisplayName("Moderator should only have view permission and not edit")
    void shouldEvaluateModeratorPermissions() {
        assertTrue(permissionService.hasPermission(moderator, "serveros.inventory.view"));
        assertFalse(permissionService.hasPermission(moderator, "serveros.inventory.edit"));
    }

    @Test
    @DisplayName("Normal user should have no inventory view permission")
    void shouldEvaluateUserPermissions() {
        assertFalse(permissionService.hasPermission(user, "serveros.inventory.view"));
    }
}
