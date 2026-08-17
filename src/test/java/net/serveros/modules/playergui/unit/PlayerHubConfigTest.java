package net.serveros.modules.playergui.unit;

import net.serveros.core.config.ConfigFile;
import net.serveros.modules.playergui.model.DisabledFeatureBehavior;
import net.serveros.modules.playergui.model.PlayerHubConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class PlayerHubConfigTest {

    @Test
    @DisplayName("Should return sensible defaults when config is null")
    void testDefaultValues() {
        PlayerHubConfig config = PlayerHubConfig.loadFrom(null);

        assertTrue(config.enabled());
        assertEquals(5, config.hubRows());
        assertEquals(DisabledFeatureBehavior.GRAY_OUT, config.disabledFeatureBehavior());
        assertNotNull(config.hubTitle());
        assertNotNull(config.profileTitle());
        assertNotNull(config.rankInfoTitle());
        assertNotNull(config.preferencesTitle());
        assertNotNull(config.serverInfoTitle());
        assertNotNull(config.tpaHubTitle());
        assertTrue(config.soundOpenEnabled());
        assertEquals("UI_BUTTON_CLICK", config.soundOpen());
    }

    @Test
    @DisplayName("Should parse custom config values correctly")
    void testCustomConfigParsing() {
        ConfigFile file = Mockito.mock(ConfigFile.class);
        when(file.getBoolean("player-gui.enabled", true)).thenReturn(true);
        when(file.getString("player-gui.hub.title", "<gradient:#00c6ff:#0072ff><bold>ServerOS Player Hub</bold></gradient>"))
                .thenReturn("<gold>Custom Hub</gold>");
        when(file.getInt("player-gui.hub.rows", 5)).thenReturn(6);
        when(file.getString("player-gui.hub.disabled-feature-behavior", "GRAY_OUT")).thenReturn("HIDE");

        PlayerHubConfig config = PlayerHubConfig.loadFrom(file);

        assertTrue(config.enabled());
        assertEquals("<gold>Custom Hub</gold>", config.hubTitle());
        assertEquals(6, config.hubRows());
        assertEquals(DisabledFeatureBehavior.HIDE, config.disabledFeatureBehavior());
    }

    @Test
    @DisplayName("Should parse DisabledFeatureBehavior case-insensitively and handle fallback")
    void testDisabledFeatureBehaviorParsing() {
        assertEquals(DisabledFeatureBehavior.HIDE, DisabledFeatureBehavior.fromString("hide"));
        assertEquals(DisabledFeatureBehavior.HIDE, DisabledFeatureBehavior.fromString("HIDE"));
        assertEquals(DisabledFeatureBehavior.GRAY_OUT, DisabledFeatureBehavior.fromString("gray_out"));
        assertEquals(DisabledFeatureBehavior.GRAY_OUT, DisabledFeatureBehavior.fromString("gray-out"));
        assertEquals(DisabledFeatureBehavior.GRAY_OUT, DisabledFeatureBehavior.fromString("invalid-behavior"));
        assertEquals(DisabledFeatureBehavior.GRAY_OUT, DisabledFeatureBehavior.fromString(null));
    }
}
