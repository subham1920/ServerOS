package net.serveros.modules.tablist.unit;

import net.serveros.core.config.ConfigFile;
import net.serveros.modules.tablist.model.TabSortMode;
import net.serveros.modules.tablist.model.TablistConfig;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

class TablistConfigTest {

    @Test
    @DisplayName("Should load default configuration correctly when config file is null")
    void testDefaultConfig() {
        TablistConfig config = TablistConfig.defaultDefaults();

        assertThat(config.enabled()).isTrue();
        assertThat(config.headerEnabled()).isTrue();
        assertThat(config.footerEnabled()).isTrue();
        assertThat(config.sortMode()).isEqualTo(TabSortMode.RANK_DESCENDING);
        assertThat(config.nameFormat()).isEqualTo("<rank_prefix><display_name><rank_suffix>");
    }

    @Test
    @DisplayName("Should parse custom config values from ConfigFile")
    void testCustomConfigFileParsing() {
        ConfigFile mockConfig = Mockito.mock(ConfigFile.class);

        when(mockConfig.getBoolean(eq("tablist.enabled"), anyBoolean())).thenReturn(true);
        when(mockConfig.getBoolean(eq("tablist.header.enabled"), anyBoolean())).thenReturn(false);
        when(mockConfig.getStringList(eq("tablist.header.lines"))).thenReturn(List.of("<red>Header</red>"));
        when(mockConfig.getBoolean(eq("tablist.footer.enabled"), anyBoolean())).thenReturn(true);
        when(mockConfig.getStringList(eq("tablist.footer.lines"))).thenReturn(List.of("<blue>Footer</blue>"));
        when(mockConfig.getString(eq("tablist.player-list.name-format"), anyString())).thenReturn("<player>");
        when(mockConfig.getBoolean(eq("tablist.player-list.show-ping"), anyBoolean())).thenReturn(true);
        when(mockConfig.getString(eq("tablist.player-list.sorting.mode"), anyString())).thenReturn("STAFF_FIRST");
        when(mockConfig.getInt(eq("tablist.update-intervals.ping-and-counts-ticks"), anyInt())).thenReturn(60);

        TablistConfig config = TablistConfig.loadFrom(mockConfig);

        assertThat(config.headerEnabled()).isFalse();
        assertThat(config.headerLines()).containsExactly("<red>Header</red>");
        assertThat(config.nameFormat()).isEqualTo("<player>");
        assertThat(config.showPing()).isTrue();
        assertThat(config.sortMode()).isEqualTo(TabSortMode.STAFF_FIRST);
        assertThat(config.updateIntervalTicks()).isEqualTo(60);
    }
}
