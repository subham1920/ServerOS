package net.serveros.message;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.core.message.PlaceholderRegistry;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class MessageServiceTest {

    @Test
    @DisplayName("PlaceholderRegistry should resolve global and dynamic placeholders")
    void testPlaceholderResolution() {
        PlaceholderRegistry registry = new PlaceholderRegistry();
        registry.setGlobal("prefix", "[ServerOS] ");
        registry.setGlobal("version", "1.0.0");

        TagResolver resolver = registry.buildResolver(
                PlaceholderRegistry.of("player", "Subham"),
                PlaceholderRegistry.of("count", 42)
        );

        String template = "<prefix>Hello <player>, you have <count> points! (v<version>)";
        Component parsed = MiniMessage.miniMessage().deserialize(template, resolver);

        String plainText = PlainTextComponentSerializer.plainText().serialize(parsed);
        assertThat(plainText).isEqualTo("[ServerOS] Hello Subham, you have 42 points! (v1.0.0)");
    }
}
