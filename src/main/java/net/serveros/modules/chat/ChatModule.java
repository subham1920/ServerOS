package net.serveros.modules.chat;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.chat.command.*;
import net.serveros.modules.chat.listener.ChatPipelineListener;
import net.serveros.modules.chat.service.ChatService;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.StaffModule;
import net.serveros.modules.staff.service.StaffChatService;
import net.serveros.modules.staff.service.VanishService;

import java.util.List;

/**
 * Chat Module for ServerOS providing modern Adventure Component formatting, rank prefixes/suffixes,
 * interactive display names, mentions, channels (Global/Local), anti-spam, ignore lists, and GUIs.
 */
public class ChatModule extends AbstractModule {

    private ChatService chatService;

    public ChatModule(ServerOSPlugin plugin) {
        super(plugin, ModuleMetadata.builder("chat", "Chat")
                .description("Modern, configurable, GUI-first chat formatting, mentions, anti-spam, and channels")
                .version("1.0.0")
                .dependencies(List.of())
                .optionalDependencies(List.of("ranks", "staff", "player-management"))
                .build());
    }

    @Override
    public void onEnable() {
        ConfigFile config = getModuleConfig();

        // Resolve optional service integrations
        PunishmentService punishmentService = null;
        PlayerFreezeService freezeService = null;
        var optPlayers = getPlugin().getModuleManager().getModule("player-management");
        if (optPlayers.isPresent() && optPlayers.get() instanceof PlayerManagementModule playersModule) {
            punishmentService = playersModule.getPunishmentService();
            freezeService = playersModule.getFreezeService();
        }

        StaffChatService staffChatService = null;
        VanishService vanishService = null;
        var optStaff = getPlugin().getModuleManager().getModule("staff");
        if (optStaff.isPresent() && optStaff.get() instanceof StaffModule staffModule) {
            staffChatService = staffModule.getStaffChatService();
            vanishService = staffModule.getVanishService();
        }

        RankService rankService = null;
        var optRanks = getPlugin().getModuleManager().getModule("ranks");
        if (optRanks.isPresent() && optRanks.get() instanceof RanksModule ranksModule) {
            rankService = ranksModule.getRankService();
        }

        this.chatService = new ChatService(
                getPlugin(),
                punishmentService,
                freezeService,
                staffChatService,
                rankService,
                vanishService,
                config
        );

        // Register listeners
        registerListener(new ChatPipelineListener(chatService));

        // Register commands
        getPlugin().getCommandService().registerCommand(new ChatCommand(getPlugin(), chatService));
        getPlugin().getCommandService().registerCommand(new ChannelCommand(getPlugin(), chatService));
        getPlugin().getCommandService().registerCommand(new GlobalChatCommand(getPlugin(), chatService));
        getPlugin().getCommandService().registerCommand(new LocalChatCommand(getPlugin(), chatService));
        getPlugin().getCommandService().registerCommand(new IgnoreCommand(getPlugin(), chatService));
        getPlugin().getCommandService().registerCommand(new UnignoreCommand(getPlugin(), chatService));
        getPlugin().getCommandService().registerCommand(new IgnoreListCommand(getPlugin(), chatService));

        getLogger().info("ChatModule enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (chatService != null) {
            chatService.shutdown();
        }
        getLogger().info("ChatModule disabled cleanly.");
    }

    @Override
    public void onReload() {
        super.onReload();
        if (chatService != null) {
            chatService.reloadConfig(getModuleConfig());
        }
    }

    public ChatService getChatService() {
        return chatService;
    }
}
