package net.serveros.modules.ranks.unit;

import net.serveros.modules.ranks.model.EffectiveRank;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class EffectiveRankModelTest {

    @Test
    @DisplayName("Should correctly construct permanent EffectiveRank with default values")
    void testPermanentEffectiveRank() {
        EffectiveRank rank = new EffectiveRank(
                "Internal",
                "admin",
                "<red>Admin</red>",
                800,
                "[Admin] ",
                "",
                Map.of("vip_lounge", "true"),
                false,
                0L
        );

        assertThat(rank.providerName()).isEqualTo("Internal");
        assertThat(rank.primaryGroupId()).isEqualTo("admin");
        assertThat(rank.displayName()).isEqualTo("<red>Admin</red>");
        assertThat(rank.weight()).isEqualTo(800);
        assertThat(rank.prefix()).isEqualTo("[Admin] ");
        assertThat(rank.suffix()).isEmpty();
        assertThat(rank.isPermanent()).isTrue();
        assertThat(rank.isExpired()).isFalse();
        assertThat(rank.getRemainingMillis()).isEqualTo(-1L);
        assertThat(rank.metadata()).containsEntry("vip_lounge", "true");
    }

    @Test
    @DisplayName("Should correctly identify active and expired temporary EffectiveRank")
    void testTemporaryEffectiveRank() {
        long future = System.currentTimeMillis() + 60_000L;
        EffectiveRank active = new EffectiveRank(
                "LuckPerms",
                "vip",
                "VIP",
                100,
                "[VIP] ",
                "",
                Map.of(),
                true,
                future
        );

        assertThat(active.isPermanent()).isFalse();
        assertThat(active.isExpired()).isFalse();
        assertThat(active.getRemainingMillis()).isGreaterThan(0L);

        long past = System.currentTimeMillis() - 10_000L;
        EffectiveRank expired = new EffectiveRank(
                "LuckPerms",
                "vip",
                "VIP",
                100,
                "[VIP] ",
                "",
                Map.of(),
                true,
                past
        );

        assertThat(expired.isPermanent()).isFalse();
        assertThat(expired.isExpired()).isTrue();
        assertThat(expired.getRemainingMillis()).isEqualTo(0L);
    }
}
