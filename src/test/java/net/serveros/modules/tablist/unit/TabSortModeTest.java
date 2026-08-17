package net.serveros.modules.tablist.unit;

import net.serveros.modules.tablist.model.TabSortMode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TabSortModeTest {

    @Test
    @DisplayName("Should cycle through all TabSortMode values correctly")
    void testNextModeCycle() {
        TabSortMode mode = TabSortMode.RANK_DESCENDING;
        mode = mode.next();
        assertThat(mode).isEqualTo(TabSortMode.RANK_ASCENDING);

        mode = mode.next();
        assertThat(mode).isEqualTo(TabSortMode.ALPHABETICAL);

        mode = mode.next();
        assertThat(mode).isEqualTo(TabSortMode.STAFF_FIRST);

        mode = mode.next();
        assertThat(mode).isEqualTo(TabSortMode.RANK_DESCENDING);
    }

    @Test
    @DisplayName("Should parse case-insensitive and hyphenated strings")
    void testFromStringParsing() {
        assertThat(TabSortMode.fromString("rank-descending", TabSortMode.ALPHABETICAL)).isEqualTo(TabSortMode.RANK_DESCENDING);
        assertThat(TabSortMode.fromString("STAFF_FIRST", TabSortMode.ALPHABETICAL)).isEqualTo(TabSortMode.STAFF_FIRST);
        assertThat(TabSortMode.fromString("invalid", TabSortMode.ALPHABETICAL)).isEqualTo(TabSortMode.ALPHABETICAL);
        assertThat(TabSortMode.fromString(null, TabSortMode.RANK_DESCENDING)).isEqualTo(TabSortMode.RANK_DESCENDING);
    }
}
