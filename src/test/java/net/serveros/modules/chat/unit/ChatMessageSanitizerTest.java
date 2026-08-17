package net.serveros.modules.chat.unit;

import net.serveros.modules.chat.service.ChatMessageSanitizer;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class ChatMessageSanitizerTest {

    private ChatMessageSanitizer sanitizer;
    private Player normalPlayer;
    private Player colorPlayer;
    private Player formatPlayer;
    private Player adminPlayer;

    @BeforeEach
    void setUp() {
        sanitizer = new ChatMessageSanitizer();
        normalPlayer = mock(Player.class);
        colorPlayer = mock(Player.class);
        formatPlayer = mock(Player.class);
        adminPlayer = mock(Player.class);

        when(normalPlayer.hasPermission("serveros.chat.color")).thenReturn(false);
        when(normalPlayer.hasPermission("serveros.chat.format")).thenReturn(false);
        when(normalPlayer.hasPermission("serveros.chat.format.all")).thenReturn(false);

        when(colorPlayer.hasPermission("serveros.chat.color")).thenReturn(true);
        when(colorPlayer.hasPermission("serveros.chat.format")).thenReturn(false);
        when(colorPlayer.hasPermission("serveros.chat.format.all")).thenReturn(false);

        when(formatPlayer.hasPermission("serveros.chat.color")).thenReturn(true);
        when(formatPlayer.hasPermission("serveros.chat.format")).thenReturn(true);
        when(formatPlayer.hasPermission("serveros.chat.format.all")).thenReturn(false);

        when(adminPlayer.hasPermission("serveros.chat.format.all")).thenReturn(true);
    }

    @Test
    @DisplayName("Normal player with no permissions should have all tags escaped")
    void testNormalPlayerEscape() {
        String input = "<red>Hello</red> <click:run_command:/op me>Click me</click>";
        String result = sanitizer.sanitize(normalPlayer, input);

        assertThat(result).contains("\\<red>");
        assertThat(result).contains("\\<click");
    }

    @Test
    @DisplayName("Color permitted player should have interactive click/hover tags stripped")
    void testColorPlayerStrippingInteractive() {
        String input = "<red>Hello</red> <click:run_command:/op me>Click me</click> <hover:show_text:'test'>Hover</hover>";
        String result = sanitizer.sanitize(colorPlayer, input);

        assertThat(result).doesNotContain("<click");
        assertThat(result).doesNotContain("<hover");
        assertThat(result).contains("<red>Hello</red>");
        assertThat(result).contains("Click me");
    }

    @Test
    @DisplayName("Color permitted player should translate legacy &a color codes")
    void testLegacyColorTranslation() {
        String input = "&aGreen &cRed &bAqua";
        String result = sanitizer.sanitize(colorPlayer, input);

        assertThat(result).contains("<green>Green");
        assertThat(result).contains("<red>Red");
        assertThat(result).contains("<aqua>Aqua");
    }

    @Test
    @DisplayName("Format permitted player should support bold and gradients while stripping clicks")
    void testFormatPlayerGradientsAndFormatting() {
        String input = "<gradient:#ff0000:#0000ff>Rainbow Text</gradient> <click:run_command:/kill>Die</click>";
        String result = sanitizer.sanitize(formatPlayer, input);

        assertThat(result).contains("<gradient:#ff0000:#0000ff>Rainbow Text</gradient>");
        assertThat(result).doesNotContain("<click");
    }

    @Test
    @DisplayName("Admin player with format.all should preserve raw MiniMessage untouched")
    void testAdminPlayerFormatAll() {
        String input = "<click:run_command:/help>Help</click>";
        String result = sanitizer.sanitize(adminPlayer, input);

        assertThat(result).isEqualTo(input);
    }
}
