package net.serveros.modules.players;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.command.*;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.gui.*;
import net.serveros.modules.players.listener.*;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.players.utility.service.PlayerUtilityService;

import java.util.List;

/**
 * Player Management Module: Unified player administration, GUI-first moderation platform,
 * staff authority hierarchy, and core utilities.
 */
public class PlayerManagementModule extends AbstractModule {

    private StaffAuthorityService authorityService;
    private PlayerProfileService profileService;
    private PunishmentService punishmentService;
    private PlayerFreezeService freezeService;
    private PlayerUtilityService utilityService;

    private ConfirmActionGui confirmActionGui;
    private DurationSelectorGui durationSelectorGui;
    private ReasonSelectorGui reasonSelectorGui;
    private PunishModalGui punishModalGui;
    private PunishmentHistoryGui historyGui;
    private PlayerListGui playerListGui;
    private PlayerProfileGui profileGui;

    private PlayerLoginListener loginListener;
    private PlayerChatListener chatListener;
    private PlayerFreezeListener freezeListener;
    private PlayerDamageListener damageListener;
    private PlayerJoinQuitListener joinQuitListener;

    public PlayerManagementModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("player-management", "Player Management")
                .description("Unified player administration, GUI-first moderation, profiles, and core utilities.")
                .version("1.0.0")
                .dependencies(List.of())
                .optionalDependencies(List.of("ranks"))
                .build());
    }

    @Override
    public void onLoad() {
        this.authorityService = new StaffAuthorityService(plugin);
        this.profileService = new PlayerProfileService(plugin);
        this.punishmentService = new PunishmentService(plugin, authorityService);
        this.freezeService = new PlayerFreezeService(plugin, punishmentService);
        this.utilityService = new PlayerUtilityService(plugin, profileService);

        // Initialize GUIs
        this.confirmActionGui = new ConfirmActionGui(plugin);
        this.durationSelectorGui = new DurationSelectorGui(plugin);
        this.reasonSelectorGui = new ReasonSelectorGui(plugin);
        this.punishModalGui = new PunishModalGui(plugin, punishmentService, authorityService, reasonSelectorGui, durationSelectorGui, confirmActionGui);
        this.historyGui = new PunishmentHistoryGui(plugin, punishmentService, confirmActionGui);
        this.playerListGui = new PlayerListGui(plugin, profileService, punishmentService, freezeService, utilityService);
        this.profileGui = new PlayerProfileGui(plugin, profileService, punishmentService, freezeService, utilityService, authorityService, punishModalGui, historyGui);

        // Cross-wire GUI references
        this.playerListGui.init(profileGui);
        this.profileGui.init(playerListGui);

        // Initialize listeners
        this.loginListener = new PlayerLoginListener(plugin, punishmentService);
        this.chatListener = new PlayerChatListener(plugin, punishmentService, freezeService);
        this.freezeListener = new PlayerFreezeListener(plugin, freezeService);
        this.damageListener = new PlayerDamageListener(utilityService, freezeService);
        this.joinQuitListener = new PlayerJoinQuitListener(profileService, punishmentService, utilityService);

        logger.debug("Player Management module components loaded.");
    }

    @Override
    public void onEnable() {
        // Load indexed profiles
        profileService.init();

        // Register listeners
        registerListener(loginListener);
        registerListener(chatListener);
        registerListener(freezeListener);
        registerListener(damageListener);
        registerListener(joinQuitListener);
        registerListener(reasonSelectorGui);

        // Register commands
        plugin.getCommandService().registerCommand(new PlayersCommand(plugin, playerListGui));
        plugin.getCommandService().registerCommand(new PlayerCommand(plugin, profileService, profileGui, playerListGui));
        plugin.getCommandService().registerCommand(new PunishCommand(plugin, profileService, punishModalGui, playerListGui));
        plugin.getCommandService().registerCommand(new BanCommand(plugin, punishmentService, profileService));
        plugin.getCommandService().registerCommand(new TempBanCommand(plugin, punishmentService, profileService));
        plugin.getCommandService().registerCommand(new UnbanCommand(plugin, punishmentService, profileService));
        plugin.getCommandService().registerCommand(new MuteCommand(plugin, punishmentService, profileService));
        plugin.getCommandService().registerCommand(new TempMuteCommand(plugin, punishmentService, profileService));
        plugin.getCommandService().registerCommand(new UnmuteCommand(plugin, punishmentService, profileService));
        plugin.getCommandService().registerCommand(new KickCommand(plugin, punishmentService));
        plugin.getCommandService().registerCommand(new WarnCommand(plugin, punishmentService, profileService));
        plugin.getCommandService().registerCommand(new WarningsCommand(plugin, profileService, historyGui));
        plugin.getCommandService().registerCommand(new HistoryCommand(plugin, profileService, historyGui));
        plugin.getCommandService().registerCommand(new FreezeCommand(plugin, freezeService));
        plugin.getCommandService().registerCommand(new UnfreezeCommand(plugin, freezeService));
        plugin.getCommandService().registerCommand(new HealCommand(plugin, utilityService));
        plugin.getCommandService().registerCommand(new FeedCommand(plugin, utilityService));
        plugin.getCommandService().registerCommand(new FlyCommand(plugin, utilityService));
        plugin.getCommandService().registerCommand(new GodCommand(plugin, utilityService));
        plugin.getCommandService().registerCommand(new SpeedCommand(plugin, utilityService));

        logger.info("Player Management module enabled successfully.");
    }

    @Override
    public void onDisable() {
        super.onDisable();

        if (profileService != null) {
            profileService.shutdown();
        }
        if (punishmentService != null) {
            punishmentService.shutdown();
        }
        if (utilityService != null) {
            utilityService.shutdown();
        }

        logger.info("Player Management module disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        logger.info("Player Management configuration reloaded.");
    }

    public StaffAuthorityService getAuthorityService() {
        return authorityService;
    }

    public PlayerProfileService getProfileService() {
        return profileService;
    }

    public PunishmentService getPunishmentService() {
        return punishmentService;
    }

    public PlayerFreezeService getFreezeService() {
        return freezeService;
    }

    public PlayerUtilityService getUtilityService() {
        return utilityService;
    }
}
