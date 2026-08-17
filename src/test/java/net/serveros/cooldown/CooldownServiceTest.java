package net.serveros.cooldown;

import net.serveros.core.cooldown.CooldownService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CooldownServiceTest {

    private CooldownService cooldownService;
    private UUID playerUuid;

    @BeforeEach
    void setUp() {
        cooldownService = new CooldownService();
        playerUuid = UUID.randomUUID();
    }

    @Test
    @DisplayName("Should track cooldowns correctly")
    void testCooldownTracking() {
        assertThat(cooldownService.isOnCooldown("tpa", playerUuid)).isFalse();

        cooldownService.setCooldown("tpa", playerUuid, Duration.ofSeconds(10));
        assertThat(cooldownService.isOnCooldown("tpa", playerUuid)).isTrue();
        assertThat(cooldownService.getRemainingSeconds("tpa", playerUuid)).isGreaterThan(5.0);

        cooldownService.resetCooldown("tpa", playerUuid);
        assertThat(cooldownService.isOnCooldown("tpa", playerUuid)).isFalse();
    }

    @Test
    @DisplayName("Should expire cooldowns after duration")
    void testCooldownExpiry() throws InterruptedException {
        cooldownService.setCooldown("quick", playerUuid, Duration.ofMillis(50));
        assertThat(cooldownService.isOnCooldown("quick", playerUuid)).isTrue();

        Thread.sleep(70);

        assertThat(cooldownService.isOnCooldown("quick", playerUuid)).isFalse();
        assertThat(cooldownService.getRemainingMillis("quick", playerUuid)).isEqualTo(0);
    }

    @Test
    @DisplayName("Should clear category")
    void testClearCategory() {
        UUID p1 = UUID.randomUUID();
        UUID p2 = UUID.randomUUID();

        cooldownService.setCooldown("home", p1, Duration.ofMinutes(1));
        cooldownService.setCooldown("home", p2, Duration.ofMinutes(1));

        assertThat(cooldownService.isOnCooldown("home", p1)).isTrue();
        assertThat(cooldownService.isOnCooldown("home", p2)).isTrue();

        cooldownService.clearCategory("home");

        assertThat(cooldownService.isOnCooldown("home", p1)).isFalse();
        assertThat(cooldownService.isOnCooldown("home", p2)).isFalse();
    }
}
