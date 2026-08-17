package net.serveros.modules.chat.model;

/**
 * Enforcement action when a player message exceeds the caps percentage threshold.
 */
public enum ChatCapsAction {
    BLOCK("Block", "Cancels message dispatch and notifies the sender."),
    WARN("Warn", "Sends a warning to the sender while dispatching the message."),
    ALLOW("Allow", "Preserves the message text without enforcement.");

    private final String displayName;
    private final String description;

    ChatCapsAction(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public static ChatCapsAction fromString(String name, ChatCapsAction def) {
        if (name == null || name.isBlank()) return def;
        for (ChatCapsAction action : values()) {
            if (action.name().equalsIgnoreCase(name)) {
                return action;
            }
        }
        return def;
    }
}
