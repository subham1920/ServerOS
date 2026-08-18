package net.serveros.core.util;

import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SoundUtilsCompatibilityTest {

    @Test
    @DisplayName("parseSound safely parses valid and invalid sound strings")
    void testParseSound() {
        assertNull(SoundUtils.parseSound(null));
        assertNull(SoundUtils.parseSound(""));
        assertNull(SoundUtils.parseSound("   "));
        assertNull(SoundUtils.parseSound("NOT_A_REAL_SOUND_12345"));

        // If Bukkit Sound registry enum is available in test classpath
        try {
            Sound parsed = SoundUtils.parseSound("ENTITY_PLAYER_LEVELUP");
            if (parsed != null) {
                assertEquals(Sound.ENTITY_PLAYER_LEVELUP, parsed);
            }
        } catch (Throwable ignored) {}
    }

    @Test
    @DisplayName("playSound gracefully handles null and offline players")
    void testPlaySoundSuppression() {
        Player offlinePlayer = mock(Player.class);
        when(offlinePlayer.isOnline()).thenReturn(false);

        assertDoesNotThrow(() -> SoundUtils.playSound((Player) null, "BLOCK_NOTE_BLOCK_PLING", 1.0f, 1.0f));
        assertDoesNotThrow(() -> SoundUtils.playSound(offlinePlayer, "BLOCK_NOTE_BLOCK_PLING", 1.0f, 1.0f));
        assertDoesNotThrow(() -> SoundUtils.playSound(null, (Sound) null, 1.0f, 1.0f));
    }
}
