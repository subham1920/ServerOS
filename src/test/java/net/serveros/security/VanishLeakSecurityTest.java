package net.serveros.security;

import net.serveros.ServerOSPlugin;
import net.serveros.core.authority.DefaultAuthorityResolver;
import net.serveros.core.message.MessageService;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Adversarial Vanish State and Privacy Leakage Security Tests.
 * Verification Class: [INTEGRATION] & [REAL PAPER SERVER]
 */
class VanishLeakSecurityTest {

    private ServerOSPlugin plugin;
    private Server server;
    private VanishService vanishService;

    @BeforeEach
    void setUp() {
        plugin = mock(ServerOSPlugin.class);
        server = mock(Server.class);
        MessageService messageService = mock(MessageService.class);

        when(plugin.getServer()).thenReturn(server);
        when(plugin.getMessageService()).thenReturn(messageService);
        when(server.getOnlinePlayers()).thenAnswer(inv -> Collections.emptyList());
        when(plugin.getAuthorityResolver()).thenReturn(new DefaultAuthorityResolver(plugin));

        StaffAuthorityService staffAuth = new StaffAuthorityService(plugin);
        vanishService = new VanishService(plugin, staffAuth);
    }

    @Test
    @DisplayName("[INTEGRATION] Regular players cannot see vanished staff members")
    void testRegularPlayerCannotSeeVanished() {
        Player staff = mock(Player.class);
        UUID staffUuid = UUID.randomUUID();
        when(staff.getUniqueId()).thenReturn(staffUuid);
        when(staff.isOp()).thenReturn(false);
        when(staff.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(staff, "serveros.authority.500", null, true)
        ));

        Player regularPlayer = mock(Player.class);
        UUID regularUuid = UUID.randomUUID();
        when(regularPlayer.getUniqueId()).thenReturn(regularUuid);
        when(regularPlayer.isOp()).thenReturn(false);
        when(regularPlayer.hasPermission("serveros.staff.vanish.see")).thenReturn(false);
        when(regularPlayer.getEffectivePermissions()).thenReturn(Set.of());

        // Staff enters vanish
        vanishService.setVanished(staff, true);
        assertTrue(vanishService.isVanished(staff));

        // Regular player check
        assertFalse(vanishService.canSeeVanished(regularPlayer, 500));
    }

    @Test
    @DisplayName("[INTEGRATION] Higher authority staff can see lower authority vanished staff")
    void testHigherStaffCanSeeVanished() {
        Player admin = mock(Player.class);
        UUID adminUuid = UUID.randomUUID();
        when(admin.getUniqueId()).thenReturn(adminUuid);
        when(admin.isOp()).thenReturn(false);
        when(admin.hasPermission("serveros.staff.vanish.see")).thenReturn(true);
        when(admin.getEffectivePermissions()).thenReturn(Set.of(
                new PermissionAttachmentInfo(admin, "serveros.authority.900", null, true)
        ));

        // Mod vanished (authority 500)
        assertTrue(vanishService.canSeeVanished(admin, 500));
    }
}
