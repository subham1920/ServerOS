package net.serveros.modules.playergui.service;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.modules.chat.ChatModule;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatPreferences;
import net.serveros.modules.chat.service.ChatPreferencesService;
import net.serveros.modules.scoreboard.ScoreboardModule;
import net.serveros.modules.scoreboard.service.ScoreboardPreferenceService;
import net.serveros.modules.tpa.TpaModule;
import net.serveros.modules.tpa.service.TpaService;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.Optional;

/**
 * Unified facade coordinating player preference toggles across individual module storage services
 * (Scoreboard, TPA, Chat) without duplicating storage schemes or schemas.
 */
public class PlayerPreferencesFacadeService {

    private final ServerOSPlugin plugin;

    public PlayerPreferencesFacadeService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    // --- Scoreboard Preferences ---

    public boolean isScoreboardAvailable() {
        return getScoreboardPreferenceService().isPresent();
    }

    public boolean isScoreboardEnabled(Player player) {
        return getScoreboardPreferenceService()
                .map(service -> service.isScoreboardEnabled(player.getUniqueId()))
                .orElse(true);
    }

    public void setScoreboardEnabled(Player player, boolean enabled) {
        getScoreboardPreferenceService().ifPresent(service -> {
            service.setScoreboardEnabled(player.getUniqueId(), enabled);
            var optScoreboardMod = plugin.getModuleManager().getModule("scoreboard");
            if (optScoreboardMod.isPresent() && optScoreboardMod.get() instanceof ScoreboardModule sbMod) {
                if (sbMod.getScoreboardService() != null) {
                    sbMod.getScoreboardService().updatePlayer(player, true);
                }
            }
        });
    }

    // --- TPA Preferences ---

    public boolean isTpaAvailable() {
        return getTpaService().isPresent();
    }

    public boolean isTpaEnabled(Player player) {
        return getTpaService()
                .map(service -> !service.isTpaDisabled(player.getUniqueId()))
                .orElse(true);
    }

    public void setTpaEnabled(Player player, boolean enabled) {
        getTpaService().ifPresent(service -> {
            boolean currentEnabled = !service.isTpaDisabled(player.getUniqueId());
            if (currentEnabled != enabled) {
                service.toggleTeleport(player);
            }
        });
    }

    // --- Chat Preferences ---

    public boolean isChatAvailable() {
        return getChatPreferencesService().isPresent();
    }

    public boolean isMentionsSoundEnabled(Player player) {
        return getChatPreferencesService()
                .map(service -> service.getPreferences(player.getUniqueId()).mentionSoundsEnabled())
                .orElse(true);
    }

    public void setMentionsSoundEnabled(Player player, boolean enabled) {
        getChatPreferencesService().ifPresent(service -> service.setMentionSounds(player.getUniqueId(), enabled));
    }

    public ChatChannel getActiveChatChannel(Player player) {
        return getChatPreferencesService()
                .map(service -> service.getPreferences(player.getUniqueId()).activeChannel())
                .orElse(ChatChannel.GLOBAL);
    }

    public ChatChannel cycleChatChannel(Player player) {
        Optional<ChatPreferencesService> optService = getChatPreferencesService();
        if (optService.isEmpty()) {
            return ChatChannel.GLOBAL;
        }

        ChatPreferencesService service = optService.get();
        ChatPreferences prefs = service.getPreferences(player.getUniqueId());
        ChatChannel next = (prefs.activeChannel() == ChatChannel.GLOBAL) ? ChatChannel.LOCAL : ChatChannel.GLOBAL;
        service.setActiveChannel(player.getUniqueId(), next);
        return next;
    }

    // --- Internal Helpers ---

    private Optional<ScoreboardPreferenceService> getScoreboardPreferenceService() {
        if (plugin.getModuleManager() == null) return Optional.empty();
        return plugin.getModuleManager().getModule("scoreboard")
                .filter(m -> m instanceof ScoreboardModule && m.getState() == ModuleState.ENABLED)
                .map(m -> ((ScoreboardModule) m).getPreferenceService());
    }

    private Optional<TpaService> getTpaService() {
        if (plugin.getModuleManager() == null) return Optional.empty();
        return plugin.getModuleManager().getModule("tpa")
                .filter(m -> m instanceof TpaModule && m.getState() == ModuleState.ENABLED)
                .map(m -> ((TpaModule) m).getTpaService());
    }

    private Optional<ChatPreferencesService> getChatPreferencesService() {
        if (plugin.getModuleManager() == null) return Optional.empty();
        return plugin.getModuleManager().getModule("chat")
                .filter(m -> m instanceof ChatModule && m.getState() == ModuleState.ENABLED)
                .map(m -> ((ChatModule) m).getChatService().getPreferencesService());
    }
}
