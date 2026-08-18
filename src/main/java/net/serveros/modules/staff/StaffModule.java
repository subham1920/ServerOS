package net.serveros.modules.staff;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.core.command.CommandService;
import net.serveros.modules.inventory.InventoryModule;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.gui.PlayerListGui;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import net.serveros.modules.staff.command.SpectateCommand;
import net.serveros.modules.staff.command.StaffChatCommand;
import net.serveros.modules.staff.command.StaffCommand;
import net.serveros.modules.staff.command.StaffToolsCommand;
import net.serveros.modules.staff.command.VanishCommand;
import net.serveros.modules.staff.listener.StaffChatListener;
import net.serveros.modules.staff.listener.StaffInteractListener;
import net.serveros.modules.staff.listener.StaffPlayerListener;
import net.serveros.modules.staff.listener.StaffSpectateListener;
import net.serveros.modules.staff.listener.StaffVanishListener;
import net.serveros.modules.staff.service.SpectateService;
import net.serveros.modules.staff.service.StaffChatService;
import net.serveros.modules.staff.service.StaffInventoryService;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.StaffNotificationService;
import net.serveros.modules.staff.service.StaffRecoveryService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.event.HandlerList;

import java.util.List;

/**
 * ServerOS Staff Mode Module.
 */
public class StaffModule extends AbstractModule {

    private StaffInventoryService inventoryService;
    private VanishService vanishService;
    private SpectateService spectateService;
    private StaffChatService staffChatService;
    private StaffNotificationService notificationService;
    private StaffRecoveryService recoveryService;
    private StaffModeService staffModeService;

    private StaffInteractListener interactListener;
    private StaffVanishListener vanishListener;
    private StaffPlayerListener playerListener;
    private StaffChatListener chatListener;
    private StaffSpectateListener spectateListener;

    public StaffModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("staff", "Staff Mode")
                .description("GUI-first administrative staff operating environment")
                .version("1.0.0")
                .dependencies(List.of())
                .optionalDependencies(List.of("player-management", "inventory"))
                .build());
    }

    @Override
    public void onEnable() {
        getLogger().info("Initializing Staff Mode Module...");

        // Resolve optional PlayerManagementModule dependencies
        StaffAuthorityService authorityService = null;
        PlayerFreezeService freezeService = null;
        PlayerUtilityService playerUtilityService = null;
        PlayerProfileService profileService = null;
        PlayerListGui playerListGui = null;

        var optPlayers = getPlugin().getModuleManager().getModule("player-management");
        if (optPlayers.isPresent() && optPlayers.get() instanceof PlayerManagementModule pmm) {
            authorityService = pmm.getAuthorityService();
            freezeService = pmm.getFreezeService();
            playerUtilityService = pmm.getUtilityService();
            profileService = pmm.getProfileService();
            if (profileService != null && pmm.getPunishmentService() != null && freezeService != null && playerUtilityService != null) {
                playerListGui = new PlayerListGui(getPlugin(), profileService, pmm.getPunishmentService(), freezeService, playerUtilityService);
            }
        }

        // Resolve optional InventoryModule dependencies
        InventoryService playerInventoryService = null;
        InventorySyncService inventorySyncService = null;

        var optInventory = getPlugin().getModuleManager().getModule("inventory");
        if (optInventory.isPresent() && optInventory.get() instanceof InventoryModule im) {
            playerInventoryService = im.getInventoryService();
            inventorySyncService = im.getSyncService();
        }

        // Initialize services
        this.inventoryService = new StaffInventoryService(getPlugin());
        this.vanishService = new VanishService(getPlugin(), authorityService);
        this.spectateService = new SpectateService(getPlugin());
        this.staffChatService = new StaffChatService(getPlugin());
        this.notificationService = new StaffNotificationService(getPlugin());
        this.recoveryService = new StaffRecoveryService(getPlugin());
        this.staffModeService = new StaffModeService(
                getPlugin(),
                inventoryService,
                vanishService,
                spectateService,
                staffChatService,
                notificationService,
                recoveryService,
                playerUtilityService
        );

        // Register listeners
        this.interactListener = new StaffInteractListener(
                getPlugin(),
                staffModeService,
                inventoryService,
                vanishService,
                spectateService,
                staffChatService,
                notificationService,
                freezeService,
                playerInventoryService,
                inventorySyncService,
                profileService
        );
        this.vanishListener = new StaffVanishListener(getPlugin(), vanishService, notificationService);
        this.playerListener = new StaffPlayerListener(getPlugin(), staffModeService, vanishService, spectateService, notificationService);
        this.chatListener = new StaffChatListener(staffChatService);
        this.spectateListener = new StaffSpectateListener(spectateService);

        registerListener(interactListener);
        registerListener(vanishListener);
        registerListener(playerListener);
        registerListener(chatListener);
        registerListener(spectateListener);

        // Register commands
        CommandService cmd = getPlugin().getCommandService();
        cmd.registerCommand(new StaffCommand(
                getPlugin(),
                staffModeService,
                vanishService,
                spectateService,
                staffChatService,
                notificationService,
                playerListGui,
                playerInventoryService,
                inventorySyncService,
                profileService
        ));
        cmd.registerCommand(new VanishCommand(getPlugin(), vanishService, notificationService));
        cmd.registerCommand(new StaffChatCommand(getPlugin(), staffChatService));
        cmd.registerCommand(new SpectateCommand(getPlugin(), spectateService));
        cmd.registerCommand(new StaffToolsCommand(getPlugin(), staffModeService, inventoryService));

        getLogger().info("Staff Mode Module enabled successfully.");
    }

    @Override
    public void onDisable() {
        getLogger().info("Disabling Staff Mode Module...");

        if (interactListener != null) HandlerList.unregisterAll(interactListener);
        if (vanishListener != null) HandlerList.unregisterAll(vanishListener);
        if (playerListener != null) HandlerList.unregisterAll(playerListener);
        if (chatListener != null) HandlerList.unregisterAll(chatListener);
        if (spectateListener != null) HandlerList.unregisterAll(spectateListener);

        if (spectateService != null) spectateService.cleanupAll();
        if (staffModeService != null) staffModeService.shutdown();
        if (vanishService != null) vanishService.shutdown();
        if (staffChatService != null) staffChatService.shutdown();
        if (notificationService != null) notificationService.shutdown();
        if (recoveryService != null) recoveryService.shutdown();

        getLogger().info("Staff Mode Module disabled.");
    }

    @Override
    public void onReload() {
        super.onReload();
        getLogger().info("Staff Mode configuration reloaded.");
    }

    public StaffModeService getStaffModeService() {
        return staffModeService;
    }

    public VanishService getVanishService() {
        return vanishService;
    }

    public SpectateService getSpectateService() {
        return spectateService;
    }

    public StaffChatService getStaffChatService() {
        return staffChatService;
    }

    public StaffNotificationService getNotificationService() {
        return notificationService;
    }

    public StaffInventoryService getInventoryService() {
        return inventoryService;
    }

    public StaffRecoveryService getRecoveryService() {
        return recoveryService;
    }
}
