package net.serveros.modules.inventory;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.core.command.CommandService;
import net.serveros.modules.inventory.command.EnderSeeCommand;
import net.serveros.modules.inventory.command.InvSeeCommand;
import net.serveros.modules.inventory.command.OffInvCommand;
import net.serveros.modules.inventory.listener.InventoryInteractListener;
import net.serveros.modules.inventory.listener.InventoryJoinListener;
import net.serveros.modules.inventory.listener.InventoryPlayerListener;
import net.serveros.modules.inventory.service.InventoryAuditService;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.inventory.service.OfflinePlayerDataLoader;
import net.serveros.modules.inventory.service.SessionTokenService;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.event.HandlerList;

import java.util.List;

/**
 * ServerOS Inventory Viewer & Offline Inventory Administration Module.
 */
public class InventoryModule extends AbstractModule {

    private SessionTokenService sessionTokenService;
    private InventoryAuditService auditService;
    private OfflinePlayerDataLoader legacyLoader;
    private InventoryService inventoryService;
    private InventorySyncService syncService;

    private InventoryInteractListener interactListener;
    private InventoryPlayerListener playerListener;
    private InventoryJoinListener joinListener;

    public InventoryModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("inventory", "Inventory Viewer")
                .description("GUI-first inventory & ender chest administration platform")
                .version("1.0.0")
                .dependencies(List.of())
                .optionalDependencies(List.of("player-management"))
                .build());
    }

    @Override
    public void onEnable() {
        getLogger().info("Initializing Inventory Viewer Module...");

        this.sessionTokenService = new SessionTokenService();
        this.auditService = new InventoryAuditService(getPlugin());
        this.legacyLoader = new OfflinePlayerDataLoader(getPlugin());
        this.inventoryService = new InventoryService(getPlugin(), sessionTokenService, auditService, legacyLoader);
        this.syncService = new InventorySyncService(getPlugin());

        // Resolve optional PlayerProfileService from PlayerManagementModule
        PlayerProfileService profileService = null;
        var optPlayers = getPlugin().getModuleManager().getModule("player-management");
        if (optPlayers.isPresent() && optPlayers.get() instanceof PlayerManagementModule pmm) {
            profileService = pmm.getProfileService();
        }

        // Register event listeners
        this.interactListener = new InventoryInteractListener();
        this.playerListener = new InventoryPlayerListener(inventoryService, syncService);
        this.joinListener = new InventoryJoinListener(inventoryService, syncService, sessionTokenService);

        registerListener(interactListener);
        registerListener(playerListener);
        registerListener(joinListener);

        // Register commands
        CommandService cmd = getPlugin().getCommandService();
        cmd.registerCommand(new InvSeeCommand(getPlugin(), inventoryService, syncService, profileService));
        cmd.registerCommand(new EnderSeeCommand(getPlugin(), inventoryService, syncService, profileService));
        cmd.registerCommand(new OffInvCommand(getPlugin(), inventoryService, syncService, profileService));

        getLogger().info("Inventory Viewer Module enabled successfully.");
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabling Inventory Viewer Module...");

        if (interactListener != null) HandlerList.unregisterAll(interactListener);
        if (playerListener != null) HandlerList.unregisterAll(playerListener);
        if (joinListener != null) HandlerList.unregisterAll(joinListener);

        if (syncService != null) syncService.shutdown();
        if (inventoryService != null) inventoryService.shutdown();
        if (auditService != null) auditService.shutdown();
        if (sessionTokenService != null) sessionTokenService.shutdown();

        getLogger().info("Inventory Viewer Module disabled.");
    }

    @Override
    public void onReload() {
        super.onReload();
        getLogger().info("Inventory Viewer configuration reloaded.");
    }

    public InventoryService getInventoryService() {
        return inventoryService;
    }

    public InventorySyncService getSyncService() {
        return syncService;
    }

    public InventoryAuditService getAuditService() {
        return auditService;
    }

    public SessionTokenService getSessionTokenService() {
        return sessionTokenService;
    }
}
