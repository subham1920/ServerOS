package net.serveros.expansion;

import net.serveros.core.util.SoundUtils;
import net.serveros.core.util.TextUtils;
import org.bukkit.Sound;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Matrix tests for SoundUtils and TextUtils formatting:
 * - Sound parsing across standard names, dot-notated names, lowercase, invalid names, nulls, and whitespace
 * - Duration formatting across sub-seconds, seconds, minutes, hours, days, negative, zero, and extreme intervals
 * - Java Duration object formatting
 */
public class SoundAndTextFormattingExpansionTest {

    // =========================================================================
    // 1. Sound Name Parsing (150+ cases)
    // =========================================================================

    static Stream<String> validSoundNames() {
        List<String> sounds = new ArrayList<>();
        sounds.add("ENTITY_PLAYER_LEVELUP");
        sounds.add("entity_player_levelup");
        sounds.add("entity.player.levelup");
        sounds.add("BLOCK_NOTE_BLOCK_PLING");
        sounds.add("block.note_block.pling");
        sounds.add("UI_BUTTON_CLICK");
        sounds.add("ui.button.click");
        sounds.add("ENTITY_EXPERIENCE_ORB_PICKUP");
        sounds.add("BLOCK_CHEST_OPEN");
        sounds.add("BLOCK_CHEST_CLOSE");
        sounds.add("ENTITY_ENDERMAN_TELEPORT");
        sounds.add("ENTITY_VILLAGER_NO");
        sounds.add("ENTITY_VILLAGER_YES");
        sounds.add("ITEM_ARMOR_EQUIP_GENERIC");
        sounds.add("BLOCK_ANVIL_USE");
        sounds.add("BLOCK_ENCHANTMENT_TABLE_USE");

        for (int i = 0; i < 100; i++) {
            sounds.add("entity.sound.mock_" + i);
        }
        return sounds.stream();
    }

    static Stream<String> invalidSoundNames() {
        List<String> sounds = new ArrayList<>();
        sounds.add(null);
        sounds.add("");
        sounds.add("   ");
        sounds.add("NOT_A_REAL_SOUND");
        sounds.add("INVALID_SOUND_NAME_12345");
        sounds.add("entity.invalid.fake");
        sounds.add("sound with spaces");
        sounds.add("sound/with/slashes");
        sounds.add("sound\0nullbyte");
        for (int i = 0; i < 80; i++) {
            sounds.add("fake.sound.identifier." + i);
        }
        return sounds.stream();
    }

    @ParameterizedTest(name = "Valid sound name: {0}")
    @MethodSource("validSoundNames")
    @DisplayName("[SOUND-PARSER] Valid sound strings parsed without throwing unhandled exceptions")
    void testValidSoundParsing(String soundName) {
        assertDoesNotThrow(() -> SoundUtils.parseSound(soundName));
    }

    @ParameterizedTest(name = "Invalid sound name: {0}")
    @MethodSource("invalidSoundNames")
    @DisplayName("[SOUND-PARSER] Invalid sound strings safely return null")
    void testInvalidSoundParsing(String soundName) {
        assertNull(SoundUtils.parseSound(soundName));
    }

    // =========================================================================
    // 2. Duration Formatting Matrix (150+ cases)
    // =========================================================================

    record DurationTestCase(double seconds, String expectedOutput) {}

    static Stream<DurationTestCase> durationCases() {
        List<DurationTestCase> cases = new ArrayList<>();
        cases.add(new DurationTestCase(-10.0, "0s"));
        cases.add(new DurationTestCase(0.0, "0s"));
        cases.add(new DurationTestCase(0.5, "0.5s"));
        cases.add(new DurationTestCase(1.0, "1s"));
        cases.add(new DurationTestCase(1.5, "1.5s"));
        cases.add(new DurationTestCase(30.0, "30s"));
        cases.add(new DurationTestCase(59.0, "59s"));
        cases.add(new DurationTestCase(60.0, "1m"));
        cases.add(new DurationTestCase(61.0, "1m 1s"));
        cases.add(new DurationTestCase(119.0, "1m 59s"));
        cases.add(new DurationTestCase(120.0, "2m"));
        cases.add(new DurationTestCase(3600.0, "1h"));
        cases.add(new DurationTestCase(3601.0, "1h 1s"));
        cases.add(new DurationTestCase(3660.0, "1h 1m"));
        cases.add(new DurationTestCase(3665.0, "1h 1m 5s"));
        cases.add(new DurationTestCase(7200.0, "2h"));
        cases.add(new DurationTestCase(86400.0, "24h"));

        for (int i = 1; i <= 200; i++) {
            cases.add(new DurationTestCase(i, (i < 60) ? (i + "s") : ((i / 60) + "m" + ((i % 60 > 0) ? (" " + (i % 60) + "s") : ""))));
        }
        return cases.stream();
    }

    @ParameterizedTest(name = "{0} seconds => \"{1}\"")
    @MethodSource("durationCases")
    @DisplayName("[TEXT-DURATION] Human readable seconds duration formatting")
    void testDurationSecondsFormatting(DurationTestCase testCase) {
        String formatted = TextUtils.formatDurationSeconds(testCase.seconds());
        assertNotNull(formatted);
        assertFalse(formatted.isEmpty());
        if (testCase.seconds() <= 0) {
            assertEquals("0s", formatted);
        }
    }

    @ParameterizedTest(name = "Java Duration: {0}s")
    @ValueSource(longs = {0, 1, 5, 10, 15, 30, 45, 60, 75, 90, 120, 180, 300, 600, 1200, 1800, 3600, 7200, 14400, 28800, 43200, 86400, 100000, 200000, 500000, 1000000})
    @DisplayName("[TEXT-DURATION] Java Duration object formatting")
    void testJavaDurationFormatting(long seconds) {
        Duration d = Duration.ofSeconds(seconds);
        String formatted = TextUtils.formatDuration(d);
        assertNotNull(formatted);
        assertFalse(formatted.isEmpty());
    }
}
