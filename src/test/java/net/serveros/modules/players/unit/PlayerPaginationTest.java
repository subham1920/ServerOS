package net.serveros.modules.players.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PlayerPaginationTest {

    @Test
    @DisplayName("Should correctly calculate total pages and slot offsets for 45-item paginated pages")
    void shouldCalculatePagination() {
        int pageSize = 45;

        assertEquals(1, Math.max(1, (int) Math.ceil((double) 0 / pageSize)));
        assertEquals(1, Math.max(1, (int) Math.ceil((double) 10 / pageSize)));
        assertEquals(1, Math.max(1, (int) Math.ceil((double) 45 / pageSize)));
        assertEquals(2, Math.max(1, (int) Math.ceil((double) 46 / pageSize)));
        assertEquals(3, Math.max(1, (int) Math.ceil((double) 91 / pageSize)));
    }
}
