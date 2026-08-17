package net.serveros.modules.homes.unit;

import net.serveros.modules.homes.model.HomeStatus;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class HomeStatusTest {

    @Test
    @DisplayName("Should correctly classify safety state")
    void testSafetyClassification() {
        assertThat(HomeStatus.SAFE.isSafe()).isTrue();
        assertThat(HomeStatus.WORLD_UNAVAILABLE.isSafe()).isFalse();
        assertThat(HomeStatus.UNSAFE_LAVA.isSafe()).isFalse();
        assertThat(HomeStatus.UNSAFE_FIRE.isSafe()).isFalse();
        assertThat(HomeStatus.UNSAFE_SUFFOCATION.isSafe()).isFalse();
        assertThat(HomeStatus.UNSAFE_VOID.isSafe()).isFalse();
        assertThat(HomeStatus.UNSAFE_LOCATION.isSafe()).isFalse();
    }

    @Test
    @DisplayName("Should return valid message keys for all states")
    void testMessageKeys() {
        for (HomeStatus status : HomeStatus.values()) {
            assertThat(status.getMessageKey()).isNotEmpty().startsWith("homes.teleport.");
        }
    }
}
