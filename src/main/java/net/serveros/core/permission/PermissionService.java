package net.serveros.core.permission;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * Service managing permission resolution, bridging between LuckPerms and internal fallback.
 */
public class PermissionService {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private PermissionProvider provider;

    public PermissionService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Permissions");
        this.provider = new InternalPermissionProvider();
    }

    public void init() {
        if (plugin.getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            try {
                this.provider = new LuckPermsPermissionProvider();
                logger.info("Hooked into LuckPerms permission provider.");
            } catch (Exception e) {
                logger.warn("LuckPerms is present but could not initialize provider. Falling back to internal provider: " + e.getMessage());
                this.provider = new InternalPermissionProvider();
            }
        } else {
            this.provider = new InternalPermissionProvider();
            logger.info("Using internal Bukkit permission provider.");
        }
    }

    public boolean hasPermission(CommandSender sender, String permission) {
        if (sender == null || permission == null) {
            return false;
        }
        return provider.hasPermission(sender, permission);
    }

    public String getPrimaryGroup(Player player) {
        return provider.getPrimaryGroup(player);
    }

    public String getPrefix(Player player) {
        return provider.getPrefix(player);
    }

    public String getSuffix(Player player) {
        return provider.getSuffix(player);
    }

    public PermissionProvider getProvider() {
        return provider;
    }

    public void setProvider(PermissionProvider provider) {
        this.provider = Objects.requireNonNull(provider, "provider cannot be null");
        logger.info("Switched active permission provider to: " + provider.getName());
    }
}
