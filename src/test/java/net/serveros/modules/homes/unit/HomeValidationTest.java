package net.serveros.modules.homes.unit;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.config.ConfigurationService;
import net.serveros.modules.homes.model.HomeResult;
import net.serveros.modules.homes.service.HomeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

class HomeValidationTest {

    private HomeService homeService;

    @BeforeEach
    void setUp() {
        ServerOSPlugin plugin = Mockito.mock(ServerOSPlugin.class);
        ConfigurationService configService = Mockito.mock(ConfigurationService.class);
        ConfigFile homesConfig = Mockito.mock(ConfigFile.class);

        when(plugin.getConfigurationService()).thenReturn(configService);
        when(configService.getModuleConfig("homes")).thenReturn(homesConfig);
        when(homesConfig.getInt("homes.max-name-length", 32)).thenReturn(32);

        homeService = new HomeService(plugin);
    }

    @Test
    @DisplayName("Should accept valid flexible home names")
    void testValidHomeNames() {
        assertThat(homeService.validateHomeName("Base")).isEqualTo(HomeResult.SUCCESS);
        assertThat(homeService.validateHomeName("my base")).isEqualTo(HomeResult.SUCCESS);
        assertThat(homeService.validateHomeName("Nether Farm 2026")).isEqualTo(HomeResult.SUCCESS);
        assertThat(homeService.validateHomeName("main-house_1")).isEqualTo(HomeResult.SUCCESS);
        assertThat(homeService.validateHomeName("End.Farm!")).isEqualTo(HomeResult.SUCCESS);
    }

    @Test
    @DisplayName("Should reject blank or null home names")
    void testBlankHomeNames() {
        assertThat(homeService.validateHomeName(null)).isEqualTo(HomeResult.INVALID_NAME);
        assertThat(homeService.validateHomeName("")).isEqualTo(HomeResult.INVALID_NAME);
        assertThat(homeService.validateHomeName("   ")).isEqualTo(HomeResult.INVALID_NAME);
    }

    @Test
    @DisplayName("Should reject names exceeding max-name-length")
    void testNameTooLong() {
        String longName = "a".repeat(33);
        assertThat(homeService.validateHomeName(longName)).isEqualTo(HomeResult.NAME_TOO_LONG);

        String exactMax = "a".repeat(32);
        assertThat(homeService.validateHomeName(exactMax)).isEqualTo(HomeResult.SUCCESS);
    }

    @Test
    @DisplayName("Should block path traversal tokens in home names")
    void testPathTraversalProtection() {
        assertThat(homeService.validateHomeName("../secret")).isEqualTo(HomeResult.INVALID_NAME);
        assertThat(homeService.validateHomeName("..\\secret")).isEqualTo(HomeResult.INVALID_NAME);
        assertThat(homeService.validateHomeName("sub/folder")).isEqualTo(HomeResult.INVALID_NAME);
        assertThat(homeService.validateHomeName("sub\\folder")).isEqualTo(HomeResult.INVALID_NAME);
        assertThat(homeService.validateHomeName("null\0byte")).isEqualTo(HomeResult.INVALID_NAME);
    }
}
