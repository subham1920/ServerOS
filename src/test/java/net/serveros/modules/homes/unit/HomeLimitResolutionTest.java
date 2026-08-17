package net.serveros.modules.homes.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.homes.service.HomeService;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class HomeLimitResolutionTest {

    private ServerOSPlugin plugin;
    private PermissionService permissionService;
    private HomeService homeService;

    @BeforeEach
    void setUp() {
        plugin = Mockito.mock(ServerOSPlugin.class);
        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        permissionService = Mockito.mock(PermissionService.class);
        ConfigFile homesConfig = Mockito.mock(ConfigFile.class);

        when(plugin.getConfigurationService()).thenReturn(configService);
        when(plugin.getPermissionService()).thenReturn(permissionService);
        when(configService.getModuleConfig("homes")).thenReturn(homesConfig);
        when(homesConfig.getInt("homes.default-limit", 5)).thenReturn(5);

        homeService = new HomeService(plugin);
    }

    @Test
    @DisplayName("Should resolve default limit when no permissions granted")
    void testDefaultLimit() {
        Player player = Mockito.mock(Player.class);
        when(player.isOp()).thenReturn(false);

        assertThat(homeService.getMaxHomes(player)).isEqualTo(5);
    }

    @Test
    @DisplayName("Should resolve highest numeric permission limit")
    void testNumericLimitPermissions() {
        Player player = Mockito.mock(Player.class);
        when(player.isOp()).thenReturn(false);

        when(permissionService.hasPermission(player, "serveros.homes.limit.3")).thenReturn(true);
        when(permissionService.hasPermission(player, "serveros.homes.limit.10")).thenReturn(true);
        when(permissionService.hasPermission(player, "serveros.homes.limit.20")).thenReturn(true);

        assertThat(homeService.getMaxHomes(player)).isEqualTo(20);
    }

    @Test
    @DisplayName("Should resolve unlimited for op or serveros.homes.unlimited")
    void testUnlimited() {
        Player normalPlayer = Mockito.mock(Player.class);
        when(normalPlayer.isOp()).thenReturn(false);
        when(permissionService.hasPermission(normalPlayer, "serveros.homes.unlimited")).thenReturn(true);

        assertThat(homeService.getMaxHomes(normalPlayer)).isEqualTo(Integer.MAX_VALUE);

        Player opPlayer = Mockito.mock(Player.class);
        when(opPlayer.isOp()).thenReturn(true);

        assertThat(homeService.getMaxHomes(opPlayer)).isEqualTo(Integer.MAX_VALUE);
    }
}
