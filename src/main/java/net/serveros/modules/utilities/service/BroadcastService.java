package net.serveros.modules.utilities.service;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Service managing global announcements with MiniMessage sanitization and audio cues.
 */
public class BroadcastService {

    private static final Pattern INTERACTIVE_TAGS = Pattern.compile("(?i)</?(click|hover|insertion)[^>]*>");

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
        Sound sound = null;
        if (config != null && config.broadcastPlaySound() && config.broadcastSound() != null) {
            try {
                sound = Sound.valueOf(config.broadcastSound());
            } catch (Throwable ignored) {}
        }

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            player.sendMessage(parsed);
            if (sound != null) {
                try {
                    player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
                } catch (Throwable ignored) {}
            }
        }
    }

    public String sanitizeMessage(String input, boolean allowInteractive) {
        if (input == null) return "";
        if (allowInteractive) return input;
        return INTERACTIVE_TAGS.matcher(input).replaceAll("");
    }
}
