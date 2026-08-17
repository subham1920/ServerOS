package net.serveros.modules.staff.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.serveros.ServerOSPlugin;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing staff chat communication and toggles.
 */
public class StaffChatService {

    private final ServerOSPlugin plugin;
    private final Set<UUID> toggledStaff = ConcurrentHashMap.newKeySet();
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public StaffChatService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public boolean isToggled(UUID staffUuid) {
        return staffUuid != null && toggledStaff.contains(staffUuid);
    }

    public boolean toggle(UUID staffUuid) {
        if (staffUuid == null) return false;
        if (toggledStaff.contains(staffUuid)) {
            toggledStaff.remove(staffUuid);
            return false;
        } else {
            toggledStaff.add(staffUuid);
            return true;
        }
    }

    public void broadcastStaffMessage(CommandSender sender, String message) {
        if (sender == null || message == null || message.isBlank()) return;

        String senderName = (sender instanceof Player p) ? p.getName() : "CONSOLE";
        String formatted = "<dark_gray>[<red>Staff<dark_gray>] <gold>" + senderName + "<dark_gray>: <white>" + message;
        Component component = miniMessage.deserialize(formatted);

        // Send to console
        if (plugin.getServer() != null) {
            plugin.getServer().getConsoleSender().sendMessage(component);

            // Send to online staff
            for (Player staff : plugin.getServer().getOnlinePlayers()) {
                if (staff.hasPermission("serveros.staff.chat")) {
                    staff.sendMessage(component);
                }
            }
        }
    }

    public void clear(UUID staffUuid) {
        if (staffUuid != null) {
            toggledStaff.remove(staffUuid);
        }
    }

    public void shutdown() {
        toggledStaff.clear();
    }
}
