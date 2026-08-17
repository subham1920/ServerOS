package net.serveros.core.integration.vault;

import net.milkbowl.vault.chat.Chat;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.permission.Permission;
import net.serveros.ServerOSPlugin;
import net.serveros.core.integration.Integration;
import net.serveros.core.logging.ServerOSLogger;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Objects;

/**
 * Integration adapter for Vault Economy, Permission, and Chat services.
 */
public class VaultIntegration implements Integration {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;

    private Economy economy;
    private Permission permission;
    private Chat chat;
    private boolean hooked = false;

    public VaultIntegration(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Integration:Vault");
    }

    @Override
    public String getName() {
        return "Vault";
    }

    @Override
    public boolean isAvailable() {
        return plugin.getServer().getPluginManager().isPluginEnabled("Vault");
    }

    @Override
    public boolean isHooked() {
        return hooked;
    }

    @Override
    public boolean initialize() {
        if (!isAvailable()) {
            logger.debug("Vault not found on server.");
            return false;
        }

        setupEconomy();
        setupPermission();
        setupChat();

        this.hooked = true;
        logger.info("Successfully hooked into Vault (Economy: " + (economy != null ? economy.getName() : "None") + ", Chat: " + (chat != null ? chat.getName() : "None") + ")");
        return true;
    }

    private void setupEconomy() {
        RegisteredServiceProvider<Economy> rsp = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        if (rsp != null) {
            this.economy = rsp.getProvider();
        }
    }

    private void setupPermission() {
        RegisteredServiceProvider<Permission> rsp = plugin.getServer().getServicesManager().getRegistration(Permission.class);
        if (rsp != null) {
            this.permission = rsp.getProvider();
        }
    }

    private void setupChat() {
        RegisteredServiceProvider<Chat> rsp = plugin.getServer().getServicesManager().getRegistration(Chat.class);
        if (rsp != null) {
            this.chat = rsp.getProvider();
        }
    }

    @Override
    public void shutdown() {
        this.economy = null;
        this.permission = null;
        this.chat = null;
        this.hooked = false;
    }

    public Economy getEconomy() {
        return economy;
    }

    public Permission getPermission() {
        return permission;
    }

    public Chat getChat() {
        return chat;
    }

    public boolean hasEconomy() {
        return economy != null;
    }
}
