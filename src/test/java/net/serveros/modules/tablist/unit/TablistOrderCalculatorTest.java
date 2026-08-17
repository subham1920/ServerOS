package net.serveros.modules.tablist.unit;

import net.serveros.modules.tablist.model.TabSortMode;
import net.serveros.modules.tablist.service.TablistOrderCalculator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TablistOrderCalculatorTest {

    @Test
    @DisplayName("RANK_DESCENDING should assign smaller integer orders to higher rank weights")
    void testRankDescending() {
        int ownerOrder = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_DESCENDING, 1000, true, "Owner");
        int adminOrder = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_DESCENDING, 800, true, "Admin");
        int modOrder = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_DESCENDING, 500, true, "Moderator");
        int playerOrder = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_DESCENDING, 0, false, "Player");

        assertThat(ownerOrder).isLessThan(adminOrder);
        assertThat(adminOrder).isLessThan(modOrder);
        assertThat(modOrder).isLessThan(playerOrder);
    }

    @Test
    @DisplayName("RANK_ASCENDING should assign smaller integer orders to lower rank weights")
    void testRankAscending() {
        int playerOrder = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_ASCENDING, 0, false, "Player");
        int modOrder = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_ASCENDING, 500, true, "Moderator");
        int adminOrder = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_ASCENDING, 800, true, "Admin");

        assertThat(playerOrder).isLessThan(modOrder);
        assertThat(modOrder).isLessThan(adminOrder);
    }

    @Test
    @DisplayName("STAFF_FIRST should prioritize staff members over non-staff regardless of rank weight")
    void testStaffFirst() {
        int staffModOrder = TablistOrderCalculator.calculateOrder(TabSortMode.STAFF_FIRST, 500, true, "ModStaff");
        int regularVipOrder = TablistOrderCalculator.calculateOrder(TabSortMode.STAFF_FIRST, 1000, false, "VipPlayer");

        assertThat(staffModOrder).isLessThan(regularVipOrder);
    }

    @Test
    @DisplayName("ALPHABETICAL should order usernames strictly alphabetically")
    void testAlphabetical() {
        int aliceOrder = TablistOrderCalculator.calculateOrder(TabSortMode.ALPHABETICAL, 0, false, "alice");
        int bobOrder = TablistOrderCalculator.calculateOrder(TabSortMode.ALPHABETICAL, 1000, true, "bob");
        int charlieOrder = TablistOrderCalculator.calculateOrder(TabSortMode.ALPHABETICAL, 500, false, "charlie");

        assertThat(aliceOrder).isLessThan(bobOrder);
        assertThat(bobOrder).isLessThan(charlieOrder);
    }

    @Test
    @DisplayName("Deterministic tie-breaking by username when rank weights are identical")
    void testEqualWeightsTieBreaking() {
        int playerA = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_DESCENDING, 500, false, "Alex");
        int playerZ = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_DESCENDING, 500, false, "Zack");

        assertThat(playerA).isLessThan(playerZ);
    }

    @Test
    @DisplayName("Should clamp extreme and negative weights safely within positive 32-bit integer range")
    void testBoundaryAndClamping() {
        int negativeWeight = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_DESCENDING, -500, false, "Test");
        int hugeWeight = TablistOrderCalculator.calculateOrder(TabSortMode.RANK_DESCENDING, 999_999, true, "Test");

        assertThat(negativeWeight).isGreaterThanOrEqualTo(0);
        assertThat(hugeWeight).isGreaterThanOrEqualTo(0);
    }
}
