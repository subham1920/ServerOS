package net.serveros.modules.staff.model;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Domain record managing individual staff preferences and notification subscriptions.
 */
public record StaffPreferences(
        UUID staffUuid,
        boolean autoVanishOnEntry,
        boolean joinNotifications,
        boolean quitNotifications,
        boolean punishmentNotifications,
        boolean freezeNotifications,
        boolean vanishNotifications,
        boolean silentChests,
        boolean teleportBypassWarmup
) {

    public static StaffPreferences defaults(UUID staffUuid) {
        return new StaffPreferences(
                staffUuid,
                true,  // auto vanish
                true,  // join notifications
                true,  // quit notifications
                true,  // punishment notifications
                true,  // freeze notifications
                true,  // vanish notifications
                true,  // silent chests
                true   // teleport bypass
        );
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("staffUuid", staffUuid.toString());
        map.put("autoVanishOnEntry", autoVanishOnEntry);
        map.put("joinNotifications", joinNotifications);
        map.put("quitNotifications", quitNotifications);
        map.put("punishmentNotifications", punishmentNotifications);
        map.put("freezeNotifications", freezeNotifications);
        map.put("vanishNotifications", vanishNotifications);
        map.put("silentChests", silentChests);
        map.put("teleportBypassWarmup", teleportBypassWarmup);
        return map;
    }

    public static StaffPreferences deserialize(Map<String, Object> map) {
        if (map == null) return null;
        UUID uuid = UUID.fromString((String) map.get("staffUuid"));
        return new StaffPreferences(
                uuid,
                Boolean.TRUE.equals(map.getOrDefault("autoVanishOnEntry", true)),
                Boolean.TRUE.equals(map.getOrDefault("joinNotifications", true)),
                Boolean.TRUE.equals(map.getOrDefault("quitNotifications", true)),
                Boolean.TRUE.equals(map.getOrDefault("punishmentNotifications", true)),
                Boolean.TRUE.equals(map.getOrDefault("freezeNotifications", true)),
                Boolean.TRUE.equals(map.getOrDefault("vanishNotifications", true)),
                Boolean.TRUE.equals(map.getOrDefault("silentChests", true)),
                Boolean.TRUE.equals(map.getOrDefault("teleportBypassWarmup", true))
        );
    }
}
