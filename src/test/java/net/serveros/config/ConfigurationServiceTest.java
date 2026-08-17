package net.serveros.config;

import net.serveros.core.config.ConfigFile;
import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import java.io.File;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigurationServiceTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("ConfigFile should write, read, and reload values")
    void testConfigFileOperations() {
        JavaPlugin plugin = Mockito.mock(JavaPlugin.class);
        File targetFile = new File(tempDir.toFile(), "test-config.yml");

        ConfigFile configFile = new ConfigFile(plugin, targetFile, null);
        configFile.set("serveros.debug", true);
        configFile.set("serveros.max_players", 100);
        configFile.save();

        assertThat(targetFile.exists()).isTrue();

        ConfigFile reloadedFile = new ConfigFile(plugin, targetFile, null);
        assertThat(reloadedFile.getBoolean("serveros.debug", false)).isTrue();
        assertThat(reloadedFile.getInt("serveros.max_players", 0)).isEqualTo(100);
        assertThat(reloadedFile.getString("serveros.missing", "fallback")).isEqualTo("fallback");
    }
}
