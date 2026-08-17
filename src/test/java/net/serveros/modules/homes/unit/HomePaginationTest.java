package net.serveros.modules.homes.unit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class HomePaginationTest {

    private int calculateTotalPages(int totalItems, int pageSize) {
        if (totalItems <= 0) return 1;
        return (int) Math.ceil((double) totalItems / pageSize);
    }

    @Test
    @DisplayName("Should compute page count accurately for 45-slot layout")
    void test45SlotLayout() {
        int pageSize = 45;

        assertThat(calculateTotalPages(0, pageSize)).isEqualTo(1);
        assertThat(calculateTotalPages(5, pageSize)).isEqualTo(1);
        assertThat(calculateTotalPages(45, pageSize)).isEqualTo(1);
        assertThat(calculateTotalPages(46, pageSize)).isEqualTo(2);
        assertThat(calculateTotalPages(90, pageSize)).isEqualTo(2);
        assertThat(calculateTotalPages(91, pageSize)).isEqualTo(3);
        assertThat(calculateTotalPages(1000, pageSize)).isEqualTo(23);
    }

    @Test
    @DisplayName("Should compute page count accurately for custom 21-slot layout")
    void test21SlotLayout() {
        int pageSize = 21;

        assertThat(calculateTotalPages(0, pageSize)).isEqualTo(1);
        assertThat(calculateTotalPages(21, pageSize)).isEqualTo(1);
        assertThat(calculateTotalPages(22, pageSize)).isEqualTo(2);
        assertThat(calculateTotalPages(100, pageSize)).isEqualTo(5);
    }

    @Test
    @DisplayName("Should accurately calculate slice bounds for arbitrary page sizes")
    void testSliceBounds() {
        int pageSize = 10;
        int totalItems = 25;

        // Page 0 (items 0..9)
        int start0 = 0 * pageSize;
        int end0 = Math.min(start0 + pageSize, totalItems);
        assertThat(start0).isEqualTo(0);
        assertThat(end0).isEqualTo(10);

        // Page 1 (items 10..19)
        int start1 = 1 * pageSize;
        int end1 = Math.min(start1 + pageSize, totalItems);
        assertThat(start1).isEqualTo(10);
        assertThat(end1).isEqualTo(20);

        // Page 2 (items 20..24)
        int start2 = 2 * pageSize;
        int end2 = Math.min(start2 + pageSize, totalItems);
        assertThat(start2).isEqualTo(20);
        assertThat(end2).isEqualTo(25);
    }
}
