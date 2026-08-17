package net.serveros.core.util;

import java.time.Duration;

/**
 * Text and formatting utility methods.
 */
public final class TextUtils {

    private TextUtils() {
    }

    /**
     * Formats seconds into a human-readable string (e.g. "2h 15m 30s", "1h", "45s", or "1.5s").
     *
     * @param seconds Total seconds
     * @return Formatted string
     */
    public static String formatDurationSeconds(double seconds) {
        if (seconds <= 0) {
            return "0s";
        }
        if (seconds < 60) {
            if (seconds == (long) seconds) {
                return String.format("%ds", (long) seconds);
            } else {
                return String.format("%.1fs", seconds);
            }
        }

        long totalSec = (long) seconds;
        long hours = totalSec / 3600;
        long minutes = (totalSec % 3600) / 60;
        long remainingSec = totalSec % 60;

        StringBuilder builder = new StringBuilder();
        if (hours > 0) {
            builder.append(hours).append("h");
        }
        if (minutes > 0) {
            if (!builder.isEmpty()) {
                builder.append(" ");
            }
            builder.append(minutes).append("m");
        }
        if (remainingSec > 0 || builder.isEmpty()) {
            if (!builder.isEmpty()) {
                builder.append(" ");
            }
            builder.append(remainingSec).append("s");
        }
        return builder.toString();
    }

    /**
     * Formats milliseconds into a human-readable string.
     *
     * @param millis Milliseconds
     * @return Formatted string
     */
    public static String formatDuration(long millis) {
        if (millis <= 0) {
            return "0s";
        }
        return formatDurationSeconds(millis / 1000.0);
    }

    /**
     * Formats a {@link Duration} into a human-readable string.
     *
     * @param duration Java Duration
     * @return Formatted string
     */
    public static String formatDuration(Duration duration) {
        if (duration == null || duration.isNegative() || duration.isZero()) {
            return "0s";
        }
        return formatDurationSeconds(duration.toMillis() / 1000.0);
    }
}
