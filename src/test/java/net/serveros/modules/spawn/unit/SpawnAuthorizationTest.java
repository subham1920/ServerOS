package net.serveros.modules.spawn.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class SpawnAuthorizationTest {

    private ServerOSPlugin plugin;
    private PermissionService permissionService;
    private ConfigurationService configurationService;
    private StaffAuthorityService staffAuthorityService;
    private SpawnAuthorizationService authService;
    private Player player;
    private Player adminPlayer;
    private ConsoleCommandSender console;

    @BeforeEach
    void setUp() {
        this.plugin = Mockito.mock(ServerOSPlugin.class);
        this.permissionService = Mockito.mock(PermissionService.class);
        this.configurationService = Mockito.mock(ConfigurationService.class);
        this.staffAuthorityService = Mockito.mock(StaffAuthorityService.class);

        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(plugin.getConfigurationService()).thenReturn(configurationService);

        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configurationService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getInt("spawn.admin.min-authority", 0)).thenReturn(0);

        this.authService = new SpawnAuthorizationService(plugin, staffAuthorityService);
        this.player = Mockito.mock(Player.class);
        this.adminPlayer = Mockito.mock(Player.class);
        this.console = Mockito.mock(ConsoleCommandSender.class);
    }

    @Test
    @DisplayName("Should permit standard teleport and info for players with permissions")
    void shouldPermitTeleportAndInfo() {
        when(permissionService.hasPermission(player, "serveros.spawn.use")).thenReturn(true);
        when(permissionService.hasPermission(player, "serveros.spawn.info")).thenReturn(true);

        assertTrue(authService.canTeleport(player));
        assertTrue(authService.canViewInfo(player));
        assertTrue(authService.canTeleport(console));
        assertTrue(authService.canViewInfo(console));
    }

    @Test
    @DisplayName("Should enforce permissions for setting and resetting spawn points")
    void shouldEnforceSetAndResetPermissions() {
        when(permissionService.hasPermission(player, "serveros.spawn.set")).thenReturn(false);
        when(permissionService.hasPermission(player, "serveros.spawn.reset")).thenReturn(false);

        assertFalse(authService.canSetSpawn(player, SpawnType.GLOBAL));
        assertFalse(authService.canResetSpawn(player, SpawnType.GLOBAL));

        when(permissionService.hasPermission(adminPlayer, "serveros.spawn.set")).thenReturn(true);
        when(permissionService.hasPermission(adminPlayer, "serveros.spawn.reset")).thenReturn(true);

        assertTrue(authService.canSetSpawn(adminPlayer, SpawnType.GLOBAL));
        assertTrue(authService.canResetSpawn(adminPlayer, SpawnType.GLOBAL));
    }

    @Test
    @DisplayName("Should enforce minimum authority threshold when configured")
    void shouldEnforceAuthorityThreshold() {
        ConfigFile config = Mockito.mock(ConfigFile.class);
        when(configurationService.getModuleConfig("spawn")).thenReturn(config);
        when(config.getInt("spawn.admin.min-authority", 0)).thenReturn(500);

        when(permissionService.hasPermission(player, "serveros.spawn.set")).thenReturn(true);
        when(staffAuthorityService.getAuthority(player)).thenReturn(300); // Below threshold 500

        assertFalse(authService.canSetSpawn(player, SpawnType.GLOBAL));

        when(staffAuthorityService.getAuthority(player)).thenReturn(500); // Meets threshold
        assertTrue(authService.canSetSpawn(player, SpawnType.GLOBAL));
    }

    @Test
    @DisplayName("Should check bypass permissions for warmup and protection")
    void shouldCheckBypassPermissions() {
        when(permissionService.hasPermission(player, "serveros.spawn.teleport.bypass-warmup")).thenReturn(true);
        when(permissionService.hasPermission(player, "serveros.spawn.protection.bypass")).thenReturn(true);

        assertTrue(authService.canBypassWarmup(player));
        assertTrue(authService.canBypassProtection(player));
    }
}
