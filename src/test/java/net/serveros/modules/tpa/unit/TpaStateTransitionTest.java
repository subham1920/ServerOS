package net.serveros.modules.tpa.unit;

import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaState;
import net.serveros.modules.tpa.model.TpaType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TpaStateTransitionTest {

    @Test
    @DisplayName("Should successfully transition from PENDING to ACCEPTED")
    void shouldTransitionPendingToAccepted() {
        TpaRequest request = TpaRequest.create(UUID.randomUUID(), "Alice", UUID.randomUUID(), "Bob", TpaType.TO_PLAYER, 120);

        assertTrue(request.transition(TpaState.PENDING, TpaState.ACCEPTED));
        assertEquals(TpaState.ACCEPTED, request.getState());
        assertTrue(request.getState().isTerminal());

        // Subsequent transition attempt must fail
        assertFalse(request.transition(TpaState.PENDING, TpaState.DENIED));
        assertEquals(TpaState.ACCEPTED, request.getState());
    }

    @Test
    @DisplayName("Should fail transitions when expected state does not match")
    void shouldFailTransitionOnMismatch() {
        TpaRequest request = TpaRequest.create(UUID.randomUUID(), "Alice", UUID.randomUUID(), "Bob", TpaType.TO_PLAYER, 120);

        assertFalse(request.transition(TpaState.DENIED, TpaState.ACCEPTED));
        assertEquals(TpaState.PENDING, request.getState());
    }

    @Test
    @DisplayName("Should recognize terminal states correctly")
    void shouldRecognizeTerminalStates() {
        assertFalse(TpaState.PENDING.isTerminal());
        assertTrue(TpaState.ACCEPTED.isTerminal());
        assertTrue(TpaState.DENIED.isTerminal());
        assertTrue(TpaState.CANCELLED.isTerminal());
        assertTrue(TpaState.EXPIRED.isTerminal());
    }
}
