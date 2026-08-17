package net.serveros.modules.scoreboard.unit;

import net.serveros.core.config.ConfigFile;
import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import net.serveros.modules.scoreboard.model.ScoreboardOwnershipMode;
import net.serveros.modules.scoreboard.model.ScoreboardTakeoverPolicy;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

class ScoreboardConfigTest {

    @Test
    @DisplayName("Should load default configuration correctly when config file is null")
    void testDefaultConfig() {
        ScoreboardConfig config = ScoreboardConfig.defaultDefaults();

        assertThat(config.enabled()).isTrue();
        assertThat(config.ownershipMode()).isEqualTo(ScoreboardOwnershipMode.SERVEROS);
        assertThat(config.restorePrevious()).isTrue();
        assertThat(config.takeoverPolicy()).isEqualTo(ScoreboardTakeoverPolicy.YIELD);
        assertThat(config.defaultTemplateId()).isEqualTo("default");
        assertThat(config.templates()).containsKey("default");
    }

    @Test
    @DisplayName("Should parse custom config values from ConfigFile")
    void testCustomConfigFileParsing() {
        ConfigFile mockConfig = Mockito.mock(ConfigFile.class);

        when(mockConfig.getBoolean(eq("scoreboard.enabled"), anyBoolean())).thenReturn(true);
        when(mockConfig.getString(eq("scoreboard.ownership.mode"), anyString())).thenReturn("disabled");
        when(mockConfig.getBoolean(eq("scoreboard.ownership.restore-previous"), anyBoolean())).thenReturn(false);
        when(mockConfig.getString(eq("scoreboard.ownership.takeover-policy"), anyString())).thenReturn("RECLAIM");
        when(mockConfig.getString(eq("scoreboard.default-template"), anyString())).thenReturn("custom");

        ScoreboardConfig config = ScoreboardConfig.loadFrom(mockConfig);

        assertThat(config.ownershipMode()).isEqualTo(ScoreboardOwnershipMode.DISABLED);
        assertThat(config.restorePrevious()).isFalse();
        assertThat(config.takeoverPolicy()).isEqualTo(ScoreboardTakeoverPolicy.RECLAIM);
        assertThat(config.defaultTemplateId()).isEqualTo("custom");
    }
}
