package net.serveros.core.integration.luckperms;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.serveros.ServerOSPlugin;
import net.serveros.core.integration.Integration;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.permission.LuckPermsPermissionProvider;

import java.util.Objects;

/**
 * Integration adapter for LuckPerms.
 */
public class LuckPermsIntegration implements Integration {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private LuckPerms luckPerms;
    private boolean hooked = false;

    public LuckPermsIntegration(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Integration:LuckPerms");
    }

    @Override
    public String getName() {
        return "LuckPerms";
    }

    @Override
    public boolean isAvailable() {
        return plugin.getServer().getPluginManager().isPluginEnabled("LuckPerms");
    }

    @Override
    public boolean isHooked() {
        return hooked;
    }

    @Override
    public boolean initialize() {
        if (!isAvailable()) {
            logger.debug("LuckPerms not found on server.");
            return false;
        }

        try {
            this.luckPerms = LuckPermsProvider.get();
            this.hooked = true;
            plugin.getPermissionService().setProvider(new LuckPermsPermissionProvider(this.luckPerms));
            logger.info("Successfully hooked into LuckPerms v" + plugin.getServer().getPluginManager().getPlugin("LuckPerms").getPluginMeta().getVersion());
            return true;
        } catch (Exception e) {
            logger.warn("Failed to hook into LuckPerms: " + e.getMessage());
            this.hooked = false;
            return false;
        }
    }

    @Override
    public void shutdown() {
        this.luckPerms = null;
        this.hooked = false;
    }

    public LuckPerms getLuckPerms() {
        return luckPerms;
    }
}
