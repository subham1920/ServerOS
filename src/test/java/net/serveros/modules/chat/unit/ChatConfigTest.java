package net.serveros.modules.chat.unit;

import net.serveros.core.config.ConfigFile;
import net.serveros.modules.chat.model.ChatCapsAction;
import net.serveros.modules.chat.model.ChatConfig;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ChatConfigTest {

    @Test
    @DisplayName("Should load default configuration when config file is null")
    void testNullConfig() {
        ChatConfig config = ChatConfig.loadFrom(null);
        assertThat(config.enabled()).isTrue();
        assertThat(config.defaultFormat()).isEqualTo("<rank_prefix><display_name><gray>: <white><message>");
        assertThat(config.antiSpamEnabled()).isTrue();
        assertThat(config.antiSpamMinIntervalMs()).isEqualTo(1000L);
        assertThat(config.capsAction()).isEqualTo(ChatCapsAction.BLOCK);
        assertThat(config.hoverEnabled()).isTrue();
        assertThat(config.ignoreEnabled()).isTrue();
        assertThat(config.localChatEnabled()).isFalse();
    }

    @Test
    @DisplayName("Should parse custom config values correctly")
    void testCustomConfig() {
        ConfigFile cf = mock(ConfigFile.class);
        YamlConfiguration yaml = new YamlConfiguration();
        when(cf.get()).thenReturn(yaml);

        when(cf.getBoolean("chat.enabled", true)).thenReturn(true);
        when(cf.getString("chat.format.default", "<rank_prefix><display_name><gray>: <white><message>"))
                .thenReturn("<gold><player></gold>: <message>");
        when(cf.getBoolean("chat.hover.enabled", true)).thenReturn(true);
        when(cf.getStringList("chat.hover.lines")).thenReturn(List.of("<player> info"));
        when(cf.getString("chat.click.suggest-command", "/msg <player> ")).thenReturn("/tell <player> ");
        when(cf.getBoolean("chat.mentions.enabled", true)).thenReturn(true);
        when(cf.getString("chat.mentions.highlight-format", "<yellow>@<player></yellow>")).thenReturn("<aqua>@<player></aqua>");
        when(cf.getBoolean("chat.mentions.sound.enabled", true)).thenReturn(true);
        when(cf.getString("chat.mentions.sound.name", "BLOCK_NOTE_BLOCK_BELL")).thenReturn("ENTITY_PLAYER_LEVELUP");
        when(cf.getDouble("chat.mentions.sound.volume", 1.0)).thenReturn(0.8);
        when(cf.getDouble("chat.mentions.sound.pitch", 1.5)).thenReturn(2.0);
        when(cf.getBoolean("chat.mentions.action-bar.enabled", true)).thenReturn(true);
        when(cf.getString("chat.mentions.action-bar.text", "<yellow><sender> mentioned you in chat!</yellow>"))
                .thenReturn("Alert: <sender>");
        when(cf.getBoolean("chat.anti-spam.enabled", true)).thenReturn(true);
        yaml.set("chat.anti-spam.minimum-interval-ms", 2000L);
        when(cf.getBoolean("chat.anti-spam.block-repeated", true)).thenReturn(true);
        when(cf.getInt("chat.anti-spam.repeated-time-window-seconds", 10)).thenReturn(15);
        when(cf.getBoolean("chat.anti-spam.caps.enabled", true)).thenReturn(true);
        when(cf.getInt("chat.anti-spam.caps.minimum-length", 6)).thenReturn(8);
        when(cf.getInt("chat.anti-spam.caps.threshold-percent", 70)).thenReturn(80);
        when(cf.getString("chat.anti-spam.caps.action", "BLOCK")).thenReturn("WARN");
        when(cf.getInt("chat.message.max-length", 256)).thenReturn(500);
        when(cf.getBoolean("chat.local.enabled", false)).thenReturn(true);
        when(cf.getDouble("chat.local.radius", 100.0)).thenReturn(50.0);
        when(cf.getString("chat.local.format", "<dark_gray>[<yellow>L</yellow>]</dark_gray> <rank_prefix><display_name><gray>: <white><message>"))
                .thenReturn("[Local] <player>: <message>");
        when(cf.getBoolean("chat.ignore.enabled", true)).thenReturn(true);

        ChatConfig config = ChatConfig.loadFrom(cf);

        assertThat(config.defaultFormat()).isEqualTo("<gold><player></gold>: <message>");
        assertThat(config.antiSpamMinIntervalMs()).isEqualTo(2000L);
        assertThat(config.capsMinLength()).isEqualTo(8);
        assertThat(config.capsThresholdPercent()).isEqualTo(80);
        assertThat(config.capsAction()).isEqualTo(ChatCapsAction.WARN);
        assertThat(config.messageMaxLength()).isEqualTo(500);
        assertThat(config.localChatEnabled()).isTrue();
        assertThat(config.localChatRadius()).isEqualTo(50.0);
    }
}
