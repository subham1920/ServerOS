package net.serveros.modules.tpa.unit;

import net.serveros.core.cooldown.CooldownService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TpaCooldownTest {

    private CooldownService cooldownService;

    @BeforeEach
    void setUp() {
        cooldownService = new CooldownService();
    }

    @Test
    @DisplayName("Should track request spam cooldowns accurately")
    void shouldTrackRequestCooldown() {
        UUID player = UUID.randomUUID();
        String category = "tpa:request";

        assertFalse(cooldownService.isOnCooldown(category, player));

        cooldownService.setCooldownSeconds(category, player, 5.0);
        assertTrue(cooldownService.isOnCooldown(category, player));
        assertTrue(cooldownService.getRemainingSeconds(category, player) > 0.0);
    }

    @Test
    @DisplayName("Should track teleport arrival cooldowns accurately")
    void shouldTrackTeleportCooldown() {
        UUID player = UUID.randomUUID();
        String category = "tpa:teleport";

        assertFalse(cooldownService.isOnCooldown(category, player));

        cooldownService.setCooldownSeconds(category, player, 30.0);
        assertTrue(cooldownService.isOnCooldown(category, player));
        assertTrue(cooldownService.getRemainingSeconds(category, player) <= 30.0);
    }
}
