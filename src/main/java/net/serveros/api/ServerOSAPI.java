package net.serveros.api;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandService;
import net.serveros.core.config.ConfigurationService;
import net.serveros.core.cooldown.CooldownService;
import net.serveros.core.gui.GuiService;
import net.serveros.core.integration.IntegrationService;
import net.serveros.core.location.LocationService;
import net.serveros.core.message.MessageService;
import net.serveros.core.module.ModuleManager;
import net.serveros.core.permission.PermissionService;
import net.serveros.core.scheduler.SchedulerService;
import net.serveros.core.storage.StorageService;

/**
 * Public API gateway for ServerOS services and module management.
 */
public interface ServerOSAPI {

    /**
     * Gets the static API singleton instance.
     *
     * @return ServerOSAPI instance
     * @throws IllegalStateException if ServerOS is not initialized
     */
    static ServerOSAPI get() {
        ServerOSPlugin plugin = ServerOSPlugin.getInstance();
        if (plugin == null) {
            throw new IllegalStateException("ServerOS is not currently initialized!");
        }
        return plugin;
    }

    ServerOSPlugin getPlugin();

    ModuleManager getModuleManager();

    ConfigurationService getConfigurationService();

    MessageService getMessageService();

    StorageService getStorageService();

    PermissionService getPermissionService();

    CommandService getCommandService();

    GuiService getGuiService();

    IntegrationService getIntegrationService();

    SchedulerService getSchedulerService();

    CooldownService getCooldownService();

    LocationService getLocationService();

    net.serveros.core.authority.AuthorityResolver getAuthorityResolver();
}
