package net.serveros.modules.tpa.unit;

import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaState;
import net.serveros.modules.tpa.model.TpaType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TpaRequestModelTest {

    @Test
    @DisplayName("Should create TpaRequest with correct timestamps and fields")
    void shouldCreateTpaRequestCorrectly() {
        UUID requester = UUID.randomUUID();
        UUID target = UUID.randomUUID();

        TpaRequest request = TpaRequest.create(requester, "Alice", target, "Bob", TpaType.TO_PLAYER, 120);

        assertNotNull(request.getRequestId());
        assertEquals(requester, request.getRequesterUuid());
        assertEquals("Alice", request.getRequesterName());
        assertEquals(target, request.getTargetUuid());
        assertEquals("Bob", request.getTargetName());
        assertEquals(TpaType.TO_PLAYER, request.getType());
        assertEquals(TpaState.PENDING, request.getState());
        assertFalse(request.isExpired());
        assertTrue(request.getRemainingSeconds() <= 120 && request.getRemainingSeconds() >= 118);
    }

    @Test
    @DisplayName("Should support TPA_HERE direction correctly")
    void shouldSupportTpaHereDirection() {
        UUID requester = UUID.randomUUID();
        UUID target = UUID.randomUUID();

        TpaRequest request = TpaRequest.create(requester, "Alice", target, "Bob", TpaType.HERE, 60);

        assertEquals(TpaType.HERE, request.getType());
        assertEquals("wants you to teleport to them", request.getType().getDisplayDescription());
    }
}
