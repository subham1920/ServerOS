package net.serveros.modules.utilities.service;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageSanitizer;
import net.serveros.core.util.SoundUtils;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * Service managing global announcements with MiniMessage sanitization and audio cues.
 */
public class BroadcastService {

    private final ServerOSPlugin plugin;

    public BroadcastService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public void broadcast(CommandSender sender, String rawMessage, ServerUtilityConfig config) {
        Objects.requireNonNull(rawMessage, "rawMessage cannot be null");
        if (rawMessage.isBlank()) return;

        boolean allowInteractive = (sender instanceof ConsoleCommandSender) ||
                (sender != null && sender.hasPermission("serveros.utilities.broadcast.formatting.all"));

        String sanitized = sanitizeMessage(rawMessage, allowInteractive);
        String prefix = (config != null) ? config.broadcastPrefix() : "<dark_gray>[<gradient:#ff512f:#dd2476><bold>ANNOUNCEMENT</bold></gradient>]</dark_gray> ";
        Component parsed = plugin.getMessageService().parse(prefix + sanitized);

        // Send to console
        plugin.getServer().getConsoleSender().sendMessage(parsed);

        // Send to all online players and play sound
        String soundName = (config != null && config.broadcastPlaySound()) ? config.broadcastSound() : null;

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            player.sendMessage(parsed);
            if (soundName != null) {
                SoundUtils.playSound(player, soundName, 1.0f, 1.0f);
            }
        }
    }

    public String sanitizeMessage(String input, boolean allowInteractive) {
        if (input == null) return "";
        if (allowInteractive) return input;
        return MessageSanitizer.stripDangerousTags(input);
    }
}
