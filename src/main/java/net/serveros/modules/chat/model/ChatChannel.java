package net.serveros.modules.chat.model;

/**
 * Public and proximity chat channels.
 */
public enum ChatChannel {
    GLOBAL("Global", "Server-wide public chat channel.", "serveros.chat.use"),
    LOCAL("Local", "Proximity-based local chat channel.", "serveros.chat.local");

    private final String displayName;
    private final String description;
    private final String permission;

    ChatChannel(String displayName, String description, String permission) {
        this.displayName = displayName;
        this.description = description;
        this.permission = permission;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }

    public String getPermission() {
        return permission;
    }

    public static ChatChannel fromString(String name, ChatChannel def) {
        if (name == null || name.isBlank()) return def;
        for (ChatChannel channel : values()) {
            if (channel.name().equalsIgnoreCase(name) || channel.displayName.equalsIgnoreCase(name)) {
                return channel;
            }
        }
        return def;
    }
}
