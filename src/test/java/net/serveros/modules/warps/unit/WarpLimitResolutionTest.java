package net.serveros.modules.warps.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.warps.service.WarpService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class WarpLimitResolutionTest {

    private ServerOSPlugin plugin;
    private PermissionService permissionService;
    private ConfigurationService configService;
    private ConfigFile warpsConfig;
    private WarpService warpService;
    private Player player;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        permissionService = Mockito.mock(PermissionService.class);
        configService = Mockito.mock(ConfigurationService.class);
        warpsConfig = Mockito.mock(ConfigFile.class);
        player = Mockito.mock(Player.class);

        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(plugin.getConfigurationService()).thenReturn(configService);
        when(configService.getModuleConfig("warps")).thenReturn(warpsConfig);
        when(warpsConfig.getInt("warps.default-limit", 10)).thenReturn(10);

        warpService = new WarpService(plugin);
    }

    @Test
    @DisplayName("Should resolve default limit when no extra permissions are granted")
    void shouldResolveDefaultLimit() {
        when(player.isOp()).thenReturn(false);
        when(permissionService.hasPermission(any(Player.class), any())).thenReturn(false);

        int limit = warpService.getMaxWarps(player);
        assertEquals(10, limit);
    }

    @Test
    @DisplayName("Should resolve highest numeric permission limit")
    void shouldResolveHighestNumericPermission() {
        when(player.isOp()).thenReturn(false);
        when(permissionService.hasPermission(player, "serveros.warps.limit.15")).thenReturn(true);
        when(permissionService.hasPermission(player, "serveros.warps.limit.50")).thenReturn(true);

        int limit = warpService.getMaxWarps(player);
        assertEquals(50, limit);
    }

    @Test
    @DisplayName("Should resolve unlimited for OP or serveros.warps.unlimited")
    void shouldResolveUnlimited() {
        when(player.isOp()).thenReturn(false);
        when(permissionService.hasPermission(player, "serveros.warps.unlimited")).thenReturn(true);

        int limit = warpService.getMaxWarps(player);
        assertEquals(Integer.MAX_VALUE, limit);
    }
}
