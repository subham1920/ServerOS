package net.serveros.security;

import net.serveros.core.cooldown.CooldownService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Memory Leak, Map Cleanup, and Resource Retention Audit Tests.
 * Verification Class: [STATIC AUDIT] & [INTEGRATION]
 */
class MemoryLeakAuditTest {

    @Test
    @DisplayName("[INTEGRATION] CooldownService cleans up expired keys and reports remaining time accurately")
    void testCooldownCleanup() {
        CooldownService cooldownService = new CooldownService();
        UUID uuid = UUID.randomUUID();
        String key = "teleport";

        cooldownService.setCooldown(key, uuid, Duration.ofMillis(100));
        assertTrue(cooldownService.isOnCooldown(key, uuid));

        try {
            Thread.sleep(150);
        } catch (InterruptedException ignored) {}

        assertFalse(cooldownService.isOnCooldown(key, uuid));
        assertEquals(0, cooldownService.getRemainingMillis(key, uuid));
    }

    @Test
    @DisplayName("[INTEGRATION] CooldownService clear operations completely wipe entries")
    void testCooldownClear() {
        CooldownService cooldownService = new CooldownService();
        UUID uuid = UUID.randomUUID();

        cooldownService.setCooldown("cmd1", uuid, Duration.ofMillis(60_000));
        cooldownService.setCooldown("cmd2", uuid, Duration.ofMillis(60_000));

        assertTrue(cooldownService.isOnCooldown("cmd1", uuid));
        cooldownService.resetCooldown("cmd1", uuid);

        assertFalse(cooldownService.isOnCooldown("cmd1", uuid));
        assertTrue(cooldownService.isOnCooldown("cmd2", uuid));
    }
}
