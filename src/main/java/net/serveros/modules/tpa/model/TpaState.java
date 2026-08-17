package net.serveros.modules.tpa.model;

/**
 * State machine for a TPA teleport request.
 */
public enum TpaState {
    PENDING,
    ACCEPTED,
    DENIED,
    CANCELLED,
    EXPIRED;

    /**
     * Checks if this state is a terminal end-state.
     *
     * @return true if the request has reached an immutable end state
     */
    public boolean isTerminal() {
        return this != PENDING;
    }
}
