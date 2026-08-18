package net.serveros.modules.chat.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.chat.model.ChatPreferences;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Punctuation-safe mention engine discovering @Player mentions, formatting highlights,
 * and dispatching main-thread audio and action-bar alerts.
 */
public class MentionService {

    private final ServerOSPlugin plugin;
    private final VanishService vanishService;
    private final ChatPreferencesService preferencesService;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    // Characters to strip from start and end of @tokens
    private static final String PUNCTUATION = ".,!?;:()[]\"'{}<>";

    public MentionService(
            ServerOSPlugin plugin,
            VanishService vanishService,
            ChatPreferencesService preferencesService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.vanishService = vanishService;
        this.preferencesService = Objects.requireNonNull(preferencesService, "preferencesService cannot be null");
    }

    public record MentionResult(
            String formattedText,
            Set<Player> mentionedPlayers
    ) {}

    /**
     * Parses mentions from sanitized chat text, returning formatted text and the set of valid recipients.
     */
    public MentionResult processMentions(Player sender, String sanitizedText, ChatConfig config) {
        if (!config.mentionsEnabled() || sanitizedText == null || sanitizedText.isEmpty()
                || (sender != null && !sender.hasPermission("serveros.chat.mentions"))) {
            return new MentionResult(sanitizedText, Set.of());
        }

        String[] tokens = sanitizedText.split("\\s+");
        Set<Player> mentioned = new LinkedHashSet<>();
        StringBuilder resultBuilder = new StringBuilder();

        for (int i = 0; i < tokens.length; i++) {
            String token = tokens[i];
            int atIdx = token.indexOf('@');

            if (atIdx != -1) {
                String prefix = token.substring(0, atIdx);
                String rest = token.substring(atIdx + 1);

                // Strip leading/trailing punctuation from the candidate username
                int start = 0;
                while (start < rest.length() && PUNCTUATION.indexOf(rest.charAt(start)) != -1) {
                    start++;
                }
                int end = rest.length();
                while (end > start && PUNCTUATION.indexOf(rest.charAt(end - 1)) != -1) {
                    end--;
                }

                String leadingPunct = rest.substring(0, start);
                String username = (start < end) ? rest.substring(start, end) : "";
                String trailingPunct = rest.substring(end);

                Player target = findOnlinePlayer(username);

                if (target != null && canSenderMention(sender, target)) {
                    mentioned.add(target);
                    String safeName = net.kyori.adventure.text.minimessage.MiniMessage.miniMessage().escapeTags(target.getName());
                    String highlight = config.mentionHighlightFormat().replace("<player>", safeName);
                    resultBuilder.append(prefix).append(leadingPunct).append(highlight).append(trailingPunct);
                } else {
                    resultBuilder.append(token);
                }
            } else {
                resultBuilder.append(token);
            }

            if (i < tokens.length - 1) {
                resultBuilder.append(" ");
            }
        }

        return new MentionResult(resultBuilder.toString(), Collections.unmodifiableSet(mentioned));
    }

    /**
     * Dispatches sound chimes and action-bar alerts on the main server thread.
     */
    @SuppressWarnings("deprecation")
    public void dispatchNotifications(Player sender, Set<Player> mentionedPlayers, ChatConfig config) {
        if (mentionedPlayers.isEmpty() || plugin.getServer() == null) return;

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            for (Player target : mentionedPlayers) {
                if (target == null || !target.isOnline()) continue;
                if (sender != null && sender.equals(target)) continue; // Self-mention suppression

                ChatPreferences prefs = preferencesService.getPreferences(target.getUniqueId());
                if (!prefs.mentionSoundsEnabled()) continue;

                // 1. Play Sound
                if (config.mentionSoundEnabled()) {
                    net.serveros.core.util.SoundUtils.playSound(target, config.mentionSoundName(), config.mentionSoundVolume(), config.mentionSoundPitch());
                }

                // 2. Send Action Bar
                if (config.mentionActionBarEnabled()) {
                    String senderName = (sender != null) ? sender.getName() : "Someone";
                    Component bar = miniMessage.deserialize(
                            config.mentionActionBarText(),
                            Placeholder.parsed("sender", senderName)
                    );
                    target.sendActionBar(bar);
                }
            }
        });
    }

    private Player findOnlinePlayer(String name) {
        if (name == null || name.isBlank() || plugin.getServer() == null) return null;
        Player exact = plugin.getServer().getPlayerExact(name);
        if (exact != null) return exact;

        Player indexed = plugin.getServer().getPlayer(name);
        if (indexed != null && indexed.isOnline() && indexed.getName().equalsIgnoreCase(name)) {
            return indexed;
        }

        for (Player p : plugin.getServer().getOnlinePlayers()) {
            if (p.getName().equalsIgnoreCase(name)) {
                return p;
            }
        }
        return null;
    }

    private boolean canSenderMention(Player sender, Player target) {
        if (target == null || !target.isOnline()) return false;
        if (vanishService != null && vanishService.isVanished(target)) {
            if (sender == null) return true;
            return vanishService.canSeeVanished(sender, 1000);
        }
        return true;
    }
}
