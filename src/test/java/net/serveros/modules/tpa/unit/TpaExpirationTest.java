package net.serveros.modules.tpa.unit;

import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaState;
import net.serveros.modules.tpa.model.TpaType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TpaExpirationTest {

    @Test
    @DisplayName("Should detect expired requests accurately based on timestamps")
    void shouldDetectExpiredRequest() {
        UUID requester = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        long now = System.currentTimeMillis();

        // Create already-expired request (1 second in past)
        TpaRequest expiredRequest = new TpaRequest(UUID.randomUUID(), requester, "Alice", target, "Bob", TpaType.TO_PLAYER, now - 5000, now - 1000);

        assertTrue(expiredRequest.isExpired());
        assertEquals(0, expiredRequest.getRemainingSeconds());

        // Create future request (60 seconds ahead)
        TpaRequest activeRequest = new TpaRequest(UUID.randomUUID(), requester, "Alice", target, "Bob", TpaType.TO_PLAYER, now, now + 60000);

        assertFalse(activeRequest.isExpired());
        assertTrue(activeRequest.getRemainingSeconds() > 50);
    }

    @Test
    @DisplayName("Should allow atomic expiration transition only when PENDING")
    void shouldAllowAtomicExpirationOnlyWhenPending() {
        UUID requester = UUID.randomUUID();
        UUID target = UUID.randomUUID();
        long now = System.currentTimeMillis();

        TpaRequest req = new TpaRequest(UUID.randomUUID(), requester, "Alice", target, "Bob", TpaType.TO_PLAYER, now - 5000, now - 1000);

        assertTrue(req.transition(TpaState.PENDING, TpaState.EXPIRED));
        assertEquals(TpaState.EXPIRED, req.getState());

        // Cannot transition from EXPIRED to ACCEPTED
        assertFalse(req.transition(TpaState.PENDING, TpaState.ACCEPTED));
    }
}
