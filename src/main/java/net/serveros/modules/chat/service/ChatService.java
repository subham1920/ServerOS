package net.serveros.modules.chat.service;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.players.freeze.service.PlayerFreezeService;
import net.serveros.modules.players.punishment.service.PunishmentService;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.service.StaffChatService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * Main coordinator service for the ServerOS Chat Module.
 */
public class ChatService {

    private final ServerOSPlugin plugin;
    private final ChatMessageSanitizer sanitizer;
    private final ChatPreferencesService preferencesService;
    private final ChatIgnoreService ignoreService;
    private final MentionService mentionService;
    private final ChatAntiSpamService antiSpamService;
    private final ChatChannelService channelService;
    private final ChatPipeline pipeline;
    private volatile ChatConfig config;

    public ChatService(
            ServerOSPlugin plugin,
            PunishmentService punishmentService,
            PlayerFreezeService freezeService,
            StaffChatService staffChatService,
            RankService rankService,
            VanishService vanishService,
            ConfigFile configFile
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.config = ChatConfig.loadFrom(configFile);
        this.sanitizer = new ChatMessageSanitizer();
        this.preferencesService = new ChatPreferencesService(plugin.getStorageService());
        this.ignoreService = new ChatIgnoreService(preferencesService);
        this.mentionService = new MentionService(plugin, vanishService, preferencesService);
        this.antiSpamService = new ChatAntiSpamService();
        this.channelService = new ChatChannelService(preferencesService, ignoreService, vanishService);

        this.pipeline = new ChatPipeline(
                plugin,
                punishmentService,
                freezeService,
                staffChatService,
                rankService,
                sanitizer,
                mentionService,
                antiSpamService,
                channelService
        );
    }

    public ChatConfig getConfig() {
        return config;
    }

    public void reloadConfig(ConfigFile configFile) {
        this.config = ChatConfig.loadFrom(configFile);
    }

    public ChatPipeline getPipeline() {
        return pipeline;
    }

    public ChatPreferencesService getPreferencesService() {
        return preferencesService;
    }

    public ChatIgnoreService getIgnoreService() {
        return ignoreService;
    }

    public ChatChannelService getChannelService() {
        return channelService;
    }

    public ChatAntiSpamService getAntiSpamService() {
        return antiSpamService;
    }

    public MentionService getMentionService() {
        return mentionService;
    }

    public ChatMessageSanitizer getSanitizer() {
        return sanitizer;
    }

    /**
     * Clears chat history for all non-staff players by sending empty line bursts.
     */
    public void clearChat(Player initiator) {
        if (plugin.getServer() == null) return;

        Component emptyLine = Component.text(" ");
        String initiatorName = (initiator != null) ? initiator.getName() : "Console";

        for (Player online : plugin.getServer().getOnlinePlayers()) {
            if (online.hasPermission("serveros.chat.spy") || online.hasPermission("serveros.staff.mode")) {
                continue; // Staff chat is preserved
            }
            for (int i = 0; i < 100; i++) {
                online.sendMessage(emptyLine);
            }
        }

        plugin.getMessageService().broadcast("chat.clear.broadcast",
                PlaceholderRegistry.of("player", initiatorName)
        );
    }

    public void shutdown() {
        antiSpamService.clear();
        preferencesService.clear();
    }
}
