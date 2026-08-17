package net.serveros.modules.tpa.model;

/**
 * Type of teleport request.
 */
public enum TpaType {
    /**
     * Requester asks to teleport TO the target (/tpa).
     */
    TO_PLAYER,

    /**
     * Requester asks the target to teleport HERE to the requester (/tpahere).
     */
    HERE;

    /**
     * Gets the message key describing this request direction.
     *
     * @return Message key
     */
    public String getDisplayDescription() {
        return this == TO_PLAYER ? "wants to teleport to you" : "wants you to teleport to them";
    }
}
