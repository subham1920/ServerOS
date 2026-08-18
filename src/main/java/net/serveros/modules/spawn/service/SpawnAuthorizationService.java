package net.serveros.modules.spawn.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.authority.AuthorityResolver;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.spawn.model.SpawnType;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * Service managing granular authorization and staff authority verification for spawn operations.
 */
public class SpawnAuthorizationService {

    private final ServerOSPlugin plugin;
    private final AuthorityResolver authorityResolver;

    public SpawnAuthorizationService(ServerOSPlugin plugin, AuthorityResolver authorityResolver) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.authorityResolver = authorityResolver != null ? authorityResolver : plugin.getAuthorityResolver();
    }

    public int getMinAuthority() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null ? config.getInt("spawn.admin.min-authority", 0) : 0;
    }

    public boolean canTeleport(CommandSender sender) {
        if (sender == null) return false;
        if (sender instanceof ConsoleCommandSender || sender.isOp()) return true;
        return plugin.getPermissionService().hasPermission(sender, "serveros.spawn.use");
    }

    public boolean canViewInfo(CommandSender sender) {
        if (sender == null) return false;
        if (sender instanceof ConsoleCommandSender || sender.isOp()) return true;
        return plugin.getPermissionService().hasPermission(sender, "serveros.spawn.info");
    }

    public boolean canSetSpawn(CommandSender sender, SpawnType type) {
        if (sender == null) return false;
        if (sender instanceof ConsoleCommandSender || sender.isOp()) return true;

        boolean hasPerm = plugin.getPermissionService().hasPermission(sender, "serveros.spawn.set")
                || plugin.getPermissionService().hasPermission(sender, "serveros.spawn.admin");
        if (!hasPerm) return false;

        return checkAuthorityThreshold(sender);
    }

    public boolean canResetSpawn(CommandSender sender, SpawnType type) {
        if (sender == null) return false;
        if (sender instanceof ConsoleCommandSender || sender.isOp()) return true;

        boolean hasPerm = plugin.getPermissionService().hasPermission(sender, "serveros.spawn.reset")
                || plugin.getPermissionService().hasPermission(sender, "serveros.spawn.admin");
        if (!hasPerm) return false;

        return checkAuthorityThreshold(sender);
    }

    public boolean canAdmin(CommandSender sender) {
        if (sender == null) return false;
        if (sender instanceof ConsoleCommandSender || sender.isOp()) return true;

        boolean hasPerm = plugin.getPermissionService().hasPermission(sender, "serveros.spawn.admin");
        if (!hasPerm) return false;

        return checkAuthorityThreshold(sender);
    }

    public boolean canBypassWarmup(Player player) {
        if (player == null) return false;
        if (player.isOp()) return true;
        return plugin.getPermissionService().hasPermission(player, "serveros.spawn.teleport.bypass-warmup");
    }

    public boolean canBypassProtection(Player player) {
        if (player == null) return false;
        if (player.isOp()) return true;
        return plugin.getPermissionService().hasPermission(player, "serveros.spawn.protection.bypass");
    }

    private boolean checkAuthorityThreshold(CommandSender sender) {
        int minAuth = getMinAuthority();
        if (minAuth <= 0) {
            return true;
        }
        if (sender instanceof ConsoleCommandSender) {
            return true;
        }
        AuthorityResolver res = (authorityResolver != null) ? authorityResolver : plugin.getAuthorityResolver();
        if (res != null) {
            return res.getAuthority(sender) >= minAuth;
        }
        return true;
    }
}
