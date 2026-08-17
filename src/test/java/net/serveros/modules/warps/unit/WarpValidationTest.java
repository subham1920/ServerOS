package net.serveros.modules.warps.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.modules.warps.model.WarpResult;
import net.serveros.modules.warps.service.WarpService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

class WarpValidationTest {

    private WarpService warpService;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile warpsConfig = Mockito.mock(ConfigFile.class);

        when(plugin.getConfigurationService()).thenReturn(configService);
        when(configService.getModuleConfig("warps")).thenReturn(warpsConfig);
        when(warpsConfig.getInt("warps.max-name-length", 32)).thenReturn(32);

        warpService = new WarpService(plugin);
    }

    @Test
    @DisplayName("Should accept valid flexible warp names including spaces and numbers")
    void shouldAcceptValidWarpNames() {
        assertEquals(WarpResult.SUCCESS, warpService.validateWarpName("spawn"));
        assertEquals(WarpResult.SUCCESS, warpService.validateWarpName("Nether Hub"));
        assertEquals(WarpResult.SUCCESS, warpService.validateWarpName("Shopping District"));
        assertEquals(WarpResult.SUCCESS, warpService.validateWarpName("End Farm 2"));
        assertEquals(WarpResult.SUCCESS, warpService.validateWarpName("warp-1_test"));
    }

    @Test
    @DisplayName("Should block path traversal and unsafe storage tokens in warp names")
    void shouldBlockUnsafeWarpNames() {
        assertEquals(WarpResult.INVALID_NAME, warpService.validateWarpName("../spawn"));
        assertEquals(WarpResult.INVALID_NAME, warpService.validateWarpName("spawn/test"));
        assertEquals(WarpResult.INVALID_NAME, warpService.validateWarpName("spawn\\test"));
        assertEquals(WarpResult.INVALID_NAME, warpService.validateWarpName("null\0byte"));
        assertEquals(WarpResult.INVALID_NAME, warpService.validateWarpName(""));
        assertEquals(WarpResult.INVALID_NAME, warpService.validateWarpName("   "));
        assertEquals(WarpResult.INVALID_NAME, warpService.validateWarpName(null));
    }

    @Test
    @DisplayName("Should reject names exceeding max-name-length")
    void shouldRejectNamesTooLong() {
        String longName = "a".repeat(33);
        assertEquals(WarpResult.NAME_TOO_LONG, warpService.validateWarpName(longName));

        String exactMax = "a".repeat(32);
        assertEquals(WarpResult.SUCCESS, warpService.validateWarpName(exactMax));
    }
}
