package net.serveros.core.permission;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Fallback permission provider using standard Bukkit permissions and operators.
 */
public class InternalPermissionProvider implements PermissionProvider {

    @Override
    public boolean hasPermission(CommandSender sender, String permission) {
        if (sender == null || permission == null || permission.isBlank()) {
            return false;
        }
        if (sender.isOp()) {
            return true;
        }
        return sender.hasPermission(permission);
    }

    @Override
    public String getPrimaryGroup(Player player) {
        if (player != null && player.isOp()) {
            return "op";
        }
        return "default";
    }

    @Override
    public String getPrefix(Player player) {
        return "";
    }

    @Override
    public String getSuffix(Player player) {
        return "";
    }

    @Override
    public String getName() {
        return "Internal";
    }
}
