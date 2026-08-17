package net.serveros.modules.staff.model;

import org.bukkit.Material;

/**
 * Enumeration of available Staff Mode hotbar tools, their default slots, and permissions.
 */
public enum StaffToolType {

    PLAYER_BROWSER(
            0,
            Material.COMPASS,
            "staff.tool.player-browser",
            "serveros.staff.players",
            "Open Player Browser"
    ),

    TELEPORT_TOOL(
            1,
            Material.FEATHER,
            "staff.tool.teleport",
            "serveros.staff.teleport",
            "Teleport Tools"
    ),

    INSPECT_INVENTORY(
            2,
            Material.BOOK,
            "staff.tool.inspect",
            "serveros.staff.inventory",
            "Inspect Player Inventory"
    ),

    FREEZE_TOOL(
            3,
            Material.PACKED_ICE,
            "staff.tool.freeze",
            "serveros.staff.freeze",
            "Freeze Player"
    ),

    RANDOM_TELEPORT(
            4,
            Material.CLOCK,
            "staff.tool.random-tp",
            "serveros.staff.teleport.random",
            "Random Player Teleport"
    ),

    SPECTATE_TOOL(
            5,
            Material.ENDER_EYE,
            "staff.tool.spectate",
            "serveros.staff.spectate",
            "Spectate Perspective"
    ),

    STAFF_CHAT_TOGGLE(
            6,
            Material.PAPER,
            "staff.tool.staff-chat",
            "serveros.staff.chat",
            "Toggle Staff Chat"
    ),

    MODERATION_MENU(
            7,
            Material.REDSTONE_TORCH,
            "staff.tool.moderation",
            "serveros.staff.use",
            "Staff Command Center"
    ),

    EXIT_STAFF_MODE(
            8,
            Material.BARRIER,
            "staff.tool.exit",
            "serveros.staff.mode",
            "Exit Staff Mode"
    );

    private final int defaultSlot;
    private final Material defaultMaterial;
    private final String messageKey;
    private final String permission;
    private final String displayName;

    StaffToolType(int defaultSlot, Material defaultMaterial, String messageKey, String permission, String displayName) {
        this.defaultSlot = defaultSlot;
        this.defaultMaterial = defaultMaterial;
        this.messageKey = messageKey;
        this.permission = permission;
        this.displayName = displayName;
    }

    public int getDefaultSlot() {
        return defaultSlot;
    }

    public Material getDefaultMaterial() {
        return defaultMaterial;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public String getPermission() {
        return permission;
    }

    public String getDisplayName() {
        return displayName;
    }
}
