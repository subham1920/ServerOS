package net.serveros.util;

import net.serveros.core.util.TextUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class TextUtilsTest {

    @Test
    @DisplayName("Should format seconds into human readable strings")
    void testFormatDurationSeconds() {
        assertThat(TextUtils.formatDurationSeconds(0)).isEqualTo("0s");
        assertThat(TextUtils.formatDurationSeconds(5)).isEqualTo("5s");
        assertThat(TextUtils.formatDurationSeconds(5.5)).isEqualTo("5.5s");
        assertThat(TextUtils.formatDurationSeconds(60)).isEqualTo("1m");
        assertThat(TextUtils.formatDurationSeconds(90)).isEqualTo("1m 30s");
        assertThat(TextUtils.formatDurationSeconds(3600)).isEqualTo("1h");
        assertThat(TextUtils.formatDurationSeconds(3665)).isEqualTo("1h 1m 5s");
    }

    @Test
    @DisplayName("Should format Java Duration correctly")
    void testFormatDuration() {
        assertThat(TextUtils.formatDuration(null)).isEqualTo("0s");
        assertThat(TextUtils.formatDuration(Duration.ZERO)).isEqualTo("0s");
        assertThat(TextUtils.formatDuration(Duration.ofSeconds(45))).isEqualTo("45s");
        assertThat(TextUtils.formatDuration(Duration.ofMinutes(10))).isEqualTo("10m");
    }
}
