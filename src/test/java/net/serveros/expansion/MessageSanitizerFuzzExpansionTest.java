package net.serveros.expansion;

import net.serveros.core.message.MessageSanitizer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Comprehensive fuzzing and matrix tests for MessageSanitizer covering:
 * - Dangerous interactive tag stripping (<click:run_command:...>, <click:open_url:...>, <hover:...>, <insert:...>)
 * - Structural tag stripping (<translatable:...>, <keybind:...>, <score:...>, <selector:...>, <nbt:...>)
 * - Permission-based tag filtering (colors allowed vs denied, formatting allowed vs denied, interactive allowed vs denied)
 * - Legacy color code translations (&a, &c, &l, &r)
 * - Adversarial nested tags, unclosed brackets, control characters, and Unicode fuzzing
 */
public class MessageSanitizerFuzzExpansionTest {

    // =========================================================================
    // 1. Dangerous Interactive Exploit Payloads (150+ cases)
    // =========================================================================

    static Stream<String> dangerousInteractivePayloads() {
        List<String> payloads = new ArrayList<>();
        String[] actions = {"run_command", "suggest_command", "open_url", "copy_to_clipboard", "change_page"};
        String[] commands = {"/op hacker", "/stop", "/ban all", "/minecraft:give @a diamond 64", "/deop admin", "/kill @a"};
        String[] urls = {"https://malicious-site.com", "http://phishing.net/login", "file:///etc/passwd", "javascript:alert(1)"};

        for (String act : actions) {
            for (String cmd : commands) {
                payloads.add("<click:" + act + ":'" + cmd + "'>Click Here</click>");
                payloads.add("<click:" + act + ":\"" + cmd + "\">Click Here</click>");
                payloads.add("<click:" + act + ":" + cmd + ">Click Here</click>");
                payloads.add("<CLICK:" + act.toUpperCase() + ":'" + cmd + "'>Click Here</CLICK>");
            }
            for (String url : urls) {
                payloads.add("<click:" + act + ":'" + url + "'>Visit Site</click>");
            }
        }

        // Hover & Insertion tags
        String[] hovers = {"show_text", "show_item", "show_entity"};
        for (String h : hovers) {
            payloads.add("<hover:" + h + ":'Secret Hover Payload'>Hover Test</hover>");
            payloads.add("<HOVER:" + h.toUpperCase() + ":'Secret'>Hover Test</HOVER>");
        }
        for (int i = 0; i < 100; i++) {
            payloads.add("<insert:'malicious insertion text " + i + "'>Shift Click Me</insert>");
        }
        return payloads.stream();
    }

    @ParameterizedTest(name = "Stripped exploit: {0}")
    @MethodSource("dangerousInteractivePayloads")
    @DisplayName("[FUZZ-CHAT] Interactive tags are strictly stripped when interactive is disallowed")
    void testDangerousInteractiveStripping(String payload) {
        String sanitized = MessageSanitizer.sanitize(payload, true, true, false);
        assertNotNull(sanitized);
        assertFalse(sanitized.toLowerCase().contains("<click"), "Should not contain click tag");
        assertFalse(sanitized.toLowerCase().contains("<hover"), "Should not contain hover tag");
        assertFalse(sanitized.toLowerCase().contains("<insert"), "Should not contain insert tag");
    }

    // =========================================================================
    // 2. Structural Component Injection Payloads (100+ cases)
    // =========================================================================

    static Stream<String> structuralInjectionPayloads() {
        List<String> payloads = new ArrayList<>();
        String[] structuralTags = {"translatable", "translate", "keybind", "key", "score", "selector", "nbt", "font"};
        String[] payloadsData = {"item.minecraft.diamond", "key.jump", "player_kills:Notch", "@a[distance=..10]", "entity.Health", "minecraft:alt"};

        for (String tag : structuralTags) {
            for (String data : payloadsData) {
                payloads.add("<" + tag + ":'" + data + "'>");
                payloads.add("<" + tag.toUpperCase() + ":\"" + data + "\">");
                payloads.add("<" + tag + ":" + data + ">Content</" + tag + ">");
            }
        }
        for (int i = 0; i < 100; i++) {
            payloads.add("<selector:'@e[type=creeper,limit=" + i + "]'>");
            payloads.add("<nbt:block:world:0,64," + i + ":Items>");
        }
        return payloads.stream();
    }

    @ParameterizedTest(name = "Stripped structural tag: {0}")
    @MethodSource("structuralInjectionPayloads")
    @DisplayName("[FUZZ-CHAT] Structural NBT/selector/translation tags are stripped")
    void testStructuralTagStripping(String payload) {
        String sanitized = MessageSanitizer.stripDangerousTags(payload);
        assertNotNull(sanitized);
        assertFalse(sanitized.toLowerCase().contains("<selector"), "Selector tag should be stripped");
        assertFalse(sanitized.toLowerCase().contains("<translatable"), "Translatable tag should be stripped");
        assertFalse(sanitized.toLowerCase().contains("<translate"), "Translate tag should be stripped");
        assertFalse(sanitized.toLowerCase().contains("<lang"), "Lang tag should be stripped");
        assertFalse(sanitized.toLowerCase().contains("<nbt"), "NBT tag should be stripped");
        assertFalse(sanitized.toLowerCase().contains("<score"), "Score tag should be stripped");
    }

    // =========================================================================
    // 3. Color & Formatting Matrix (100+ cases)
    // =========================================================================

    static Stream<String> colorAndFormattingInputs() {
        List<String> inputs = new ArrayList<>();
        String[] colors = {"red", "green", "blue", "yellow", "gold", "aqua", "light_purple", "dark_red", "dark_blue", "black", "dark_green", "dark_aqua", "dark_purple", "gray", "dark_gray", "white"};
        String[] formats = {"bold", "italic", "underlined", "strikethrough", "obfuscated"};

        for (String c : colors) {
            for (String f : formats) {
                inputs.add("<" + c + "><" + f + ">Formatted Text</" + f + "></" + c + ">");
            }
        }
        return inputs.stream();
    }

    @ParameterizedTest(name = "All tags escaped when all flags false: {0}")
    @MethodSource("colorAndFormattingInputs")
    @DisplayName("[FUZZ-CHAT] All tags escaped when allowColors, allowFormatting, and allowInteractive are false")
    void testAllTagsDisallowed(String input) {
        String sanitized = MessageSanitizer.sanitize(input, false, false, false);
        assertNotNull(sanitized);
        assertTrue(sanitized.startsWith("\\<") || sanitized.contains("\\<"), "Tags should be escaped with backslashes");
    }

    @ParameterizedTest(name = "Legacy color translation with formatting flag false: {0}")
    @ValueSource(strings = {"&c&lBoldRed", "&a&oItalicGreen", "&e&nUnderlineYellow", "&d&mStrikePink", "&4&kObfDarkRed", "§c§lBoldRed", "§a§oItalicGreen", "§e§nUnderlineYellow", "§d§mStrikePink", "§4§kObfDarkRed"})
    @DisplayName("[FUZZ-CHAT] Legacy formatting codes not translated when allowFormatting is false")
    void testLegacyFormattingDisallowed(String input) {
        String translated = MessageSanitizer.translateLegacyColors(input, false);
        assertNotNull(translated);
        assertFalse(translated.contains("<bold>") || translated.contains("<italic>") || translated.contains("<underlined>"),
                "Formatting tags should not be generated when allowFormatting is false");
    }

    // =========================================================================
    // 4. Malformed Brackets & Unicode Fuzzing (100+ cases)
    // =========================================================================

    static Stream<String> malformedPayloads() {
        List<String> payloads = new ArrayList<>();
        payloads.add("<<<red>>Text>>");
        payloads.add("<bold<red>Text</red></bold>");
        payloads.add("<color:#12>Invalid Hex</color>");
        payloads.add("<color:#gggggg>Non Hex</color>");
        payloads.add("<unclosed tag without ending");
        payloads.add("text with > isolated bracket");
        payloads.add("text with < isolated bracket");
        payloads.add("<> empty tag");
        payloads.add("< > space tag");
        payloads.add("<:::> colon tag");
        payloads.add("<click:run_command:unclosed string");
        payloads.add("<gradient:red:blue:green:yellow:gold:aqua:black:white>Multi Gradient</gradient>");
        payloads.add("Привет мир! <red>Красный текст</red>");
        payloads.add("你好世界！ <green>绿色文本</green>");
        payloads.add("こんにちは世界！ <blue>青いテキスト</blue>");
        payloads.add("Emoji 🚀🔥✨ <yellow>Yellow</yellow>");
        for (int i = 0; i < 100; i++) {
            payloads.add("<tag_" + i + ">Nested " + i + " <deep_" + i + ">text</deep_" + i + "></tag_" + i + ">");
        }
        return payloads.stream();
    }

    @ParameterizedTest(name = "Malformed payload: {0}")
    @MethodSource("malformedPayloads")
    @DisplayName("[FUZZ-CHAT] Malformed and Unicode strings sanitize safely without throwing exceptions")
    void testMalformedAndUnicodeFuzzing(String payload) {
        assertDoesNotThrow(() -> {
            String sanitized = MessageSanitizer.sanitize(payload, true, true, false);
            assertNotNull(sanitized);
        });
    }
}
