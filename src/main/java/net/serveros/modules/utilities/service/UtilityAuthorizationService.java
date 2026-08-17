package net.serveros.modules.utilities.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.permission.PermissionService;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.players.authority.StaffAuthorityService;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;

/**
 * Centralized authorization validator for Server Utilities commands and GUI interactions.
 */
public class UtilityAuthorizationService {

    private final ServerOSPlugin plugin;

    public UtilityAuthorizationService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public boolean hasPermission(CommandSender sender, String permission) {
        if (sender == null) return false;
        if (sender instanceof ConsoleCommandSender) return true;
        if (sender.isOp()) return true;

        PermissionService permService = plugin.getPermissionService();
        if (permService == null) {
            return sender.hasPermission(permission);
        }
        return permService.hasPermission(sender, permission);
    }

    public boolean hasPermission(UUID playerUuid, String permission) {
        if (playerUuid == null) return false;
        Player online = plugin.getServer().getPlayer(playerUuid);
        if (online != null) {
            return hasPermission(online, permission);
        }

        if (plugin.getServer().getOfflinePlayer(playerUuid).isOp()) {
            return true;
        }

        if (plugin.getIntegrationService() != null && plugin.getIntegrationService().isIntegrationHooked("luckperms")) {
            try {
                net.luckperms.api.LuckPerms lp = net.luckperms.api.LuckPermsProvider.get();
                net.luckperms.api.model.user.User user = lp.getUserManager().getUser(playerUuid);
                if (user != null) {
                    return user.getCachedData().getPermissionData().checkPermission(permission).asBoolean();
                }
            } catch (Throwable ignored) {}
        }

        if (plugin.getModuleManager() != null) {
            var optRanks = plugin.getModuleManager().getModule("ranks");
            if (optRanks.isPresent() && optRanks.get() instanceof net.serveros.modules.ranks.RanksModule rankMod) {
                try {
                    var perms = rankMod.getRankService().getEffectivePermissions(playerUuid).join();
                    if (perms != null) {
                        for (var ep : perms) {
                            if (ep.node().equalsIgnoreCase(permission) && ep.value()) {
                                return true;
                            }
                        }
                    }
                } catch (Throwable ignored) {}
            }
        }

        return false;
    }

    public boolean canExecuteSensitiveAction(CommandSender sender, int minimumAuthority) {
        if (sender instanceof ConsoleCommandSender) return true;
        if (sender.isOp()) return true;

        if (plugin.getModuleManager() != null) {
            var optPlayerMgmt = plugin.getModuleManager().getModule("player-management");
            if (optPlayerMgmt.isPresent() && optPlayerMgmt.get() instanceof PlayerManagementModule pmm) {
                StaffAuthorityService authService = pmm.getAuthorityService();
                if (authService != null) {
                    return authService.getAuthority(sender) >= minimumAuthority;
                }
            }
        }
        return false;
    }
}
