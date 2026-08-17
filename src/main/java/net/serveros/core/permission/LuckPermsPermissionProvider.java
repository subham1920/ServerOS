package net.serveros.core.permission;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.query.QueryOptions;
import net.luckperms.api.util.Tristate;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * Native LuckPerms 5.5 permission provider.
 */
public class LuckPermsPermissionProvider implements PermissionProvider {

    private final LuckPerms luckPerms;

    public LuckPermsPermissionProvider() {
        this.luckPerms = LuckPermsProvider.get();
    }

    public LuckPermsPermissionProvider(LuckPerms luckPerms) {
        this.luckPerms = Objects.requireNonNull(luckPerms, "luckPerms cannot be null");
    }

    @Override
    public boolean hasPermission(CommandSender sender, String permission) {
        if (sender == null || permission == null) {
            return false;
        }
        if (sender instanceof Player player) {
            User user = luckPerms.getUserManager().getUser(player.getUniqueId());
            if (user != null) {
                QueryOptions queryOptions = luckPerms.getContextManager().getQueryOptions(player);
                Tristate result = user.getCachedData().getPermissionData(queryOptions).checkPermission(permission);
                if (result != Tristate.UNDEFINED) {
                    return result.asBoolean();
                }
            }
        }
        return sender.hasPermission(permission);
    }

    @Override
    public String getPrimaryGroup(Player player) {
        if (player == null) {
            return "default";
        }
        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user != null) {
            return user.getPrimaryGroup();
        }
        return "default";
    }

    @Override
    public String getPrefix(Player player) {
        if (player == null) {
            return "";
        }
        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user != null) {
            QueryOptions queryOptions = luckPerms.getContextManager().getQueryOptions(player);
            String prefix = user.getCachedData().getMetaData(queryOptions).getPrefix();
            return prefix != null ? prefix : "";
        }
        return "";
    }

    @Override
    public String getSuffix(Player player) {
        if (player == null) {
            return "";
        }
        User user = luckPerms.getUserManager().getUser(player.getUniqueId());
        if (user != null) {
            QueryOptions queryOptions = luckPerms.getContextManager().getQueryOptions(player);
            String suffix = user.getCachedData().getMetaData(queryOptions).getSuffix();
            return suffix != null ? suffix : "";
        }
        return "";
    }

    @Override
    public String getName() {
        return "LuckPerms";
    }

    public LuckPerms getLuckPerms() {
        return luckPerms;
    }
}
