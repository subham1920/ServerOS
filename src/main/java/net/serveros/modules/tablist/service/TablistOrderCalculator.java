package net.serveros.modules.tablist.service;

import net.serveros.modules.tablist.model.TabSortMode;

import java.util.Objects;

/**
 * Pure, deterministic mathematical calculator computing positive 32-bit integers
 * for client-side tablist ordering via {@code player.setPlayerListOrder(int)}.
 */
public final class TablistOrderCalculator {

    private static final int MAX_WEIGHT = 20_000;
    private static final int WEIGHT_MULTIPLIER = 100_000;
    private static final int STAFF_OFFSET = 1_000_000_000;
    private static final int STAFF_WEIGHT_MULTIPLIER = 45_000;

    private TablistOrderCalculator() {}

    /**
     * Calculates the deterministic player list order integer based on sort mode,
     * rank weight, staff status, and player name.
     *
     * @param mode       The active sorting mode
     * @param rankWeight The resolved rank weight
     * @param isStaff    Whether the player is considered staff
     * @param playerName The player username (used for deterministic tie-breaking)
     * @return Positive integer representing tab list order (lower values appear first)
     */
    public static int calculateOrder(TabSortMode mode, int rankWeight, boolean isStaff, String playerName) {
        Objects.requireNonNull(mode, "mode cannot be null");
        String name = (playerName != null && !playerName.isBlank()) ? playerName.toLowerCase() : "unknown";
        int clampedWeight = Math.clamp(rankWeight, 0, MAX_WEIGHT);
        int tieBreaker = computeTieBreaker(name);

        return switch (mode) {
            case RANK_DESCENDING -> {
                int inverted = MAX_WEIGHT - clampedWeight;
                long raw = ((long) inverted * WEIGHT_MULTIPLIER) + tieBreaker;
                yield (int) Math.clamp(raw, 0L, (long) Integer.MAX_VALUE);
            }
            case RANK_ASCENDING -> {
                long raw = ((long) clampedWeight * WEIGHT_MULTIPLIER) + tieBreaker;
                yield (int) Math.clamp(raw, 0L, (long) Integer.MAX_VALUE);
            }
            case STAFF_FIRST -> {
                int base = isStaff ? 0 : STAFF_OFFSET;
                int inverted = MAX_WEIGHT - clampedWeight;
                long raw = base + ((long) inverted * STAFF_WEIGHT_MULTIPLIER) + tieBreaker;
                yield (int) Math.clamp(raw, 0L, (long) Integer.MAX_VALUE);
            }
            case ALPHABETICAL -> computeAlphabeticalScore(name);
        };
    }

    /**
     * Encodes the first 3 characters of a username into a deterministic positive integer [0, 54871].
     */
    public static int computeTieBreaker(String name) {
        if (name == null || name.isEmpty()) return 0;
        int c0 = charValue(name.length() > 0 ? name.charAt(0) : 'a');
        int c1 = charValue(name.length() > 1 ? name.charAt(1) : 'a');
        int c2 = charValue(name.length() > 2 ? name.charAt(2) : 'a');

        return (c0 * 38 * 38) + (c1 * 38) + c2;
    }

    /**
     * Encodes the first 5 characters of a username into a deterministic alphabetical score [0, 79235168].
     */
    public static int computeAlphabeticalScore(String name) {
        if (name == null || name.isEmpty()) return 0;
        int c0 = charValue(name.length() > 0 ? name.charAt(0) : 'a');
        int c1 = charValue(name.length() > 1 ? name.charAt(1) : 'a');
        int c2 = charValue(name.length() > 2 ? name.charAt(2) : 'a');
        int c3 = charValue(name.length() > 3 ? name.charAt(3) : 'a');
        int c4 = charValue(name.length() > 4 ? name.charAt(4) : 'a');

        long score = ((long) c0 * 38 * 38 * 38 * 38)
                + ((long) c1 * 38 * 38 * 38)
                + ((long) c2 * 38 * 38)
                + ((long) c3 * 38)
                + c4;

        return (int) Math.clamp(score, 0L, (long) Integer.MAX_VALUE);
    }

    private static int charValue(char ch) {
        char c = Character.toLowerCase(ch);
        if (c >= '0' && c <= '9') {
            return c - '0';
        }
        if (c >= 'a' && c <= 'z') {
            return 10 + (c - 'a');
        }
        if (c == '_') {
            return 36;
        }
        return 37;
    }
}
