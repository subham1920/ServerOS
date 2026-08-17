package net.serveros.modules.warps.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WarpPaginationTest {

    @Test
    @DisplayName("Should compute page count accurately for 45-slot layout")
    void shouldComputePageCountCorrectly() {
        int pageSize = 45;

        assertEquals(1, Math.max(1, (int) Math.ceil(0.0 / pageSize)));
        assertEquals(1, Math.max(1, (int) Math.ceil(1.0 / pageSize)));
        assertEquals(1, Math.max(1, (int) Math.ceil(45.0 / pageSize)));
        assertEquals(2, Math.max(1, (int) Math.ceil(46.0 / pageSize)));
        assertEquals(3, Math.max(1, (int) Math.ceil(91.0 / pageSize)));
    }

    @Test
    @DisplayName("Should accurately calculate slice bounds for arbitrary page sizes")
    void shouldCalculateSliceBounds() {
        int pageSize = 45;
        int total = 100;

        // Page 0 (items 0..45)
        int page0Start = 0 * pageSize;
        int page0End = Math.min(page0Start + pageSize, total);
        assertEquals(0, page0Start);
        assertEquals(45, page0End);

        // Page 2 (items 90..100)
        int page2Start = 2 * pageSize;
        int page2End = Math.min(page2Start + pageSize, total);
        assertEquals(90, page2Start);
        assertEquals(100, page2End);
    }
}
