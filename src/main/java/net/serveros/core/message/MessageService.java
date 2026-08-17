package net.serveros.core.message;

import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Modern Adventure 5 message rendering and dispatching service using MiniMessage format.
 */
public class MessageService {

    private final ServerOSPlugin plugin;
    private final MiniMessage miniMessage;
    private final PlaceholderRegistry placeholderRegistry;

    public MessageService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.miniMessage = MiniMessage.miniMessage();
        this.placeholderRegistry = new PlaceholderRegistry();
    }

    public void init() {
        refreshGlobalPlaceholders();
    }

    public void refreshGlobalPlaceholders() {
        ConfigFile messagesConfig = plugin.getConfigurationService().getMessagesConfig();
        String prefix = messagesConfig != null ? messagesConfig.getString("prefix", "<gray>[<aqua>ServerOS</aqua>]</gray> ") : "<gray>[<aqua>ServerOS</aqua>]</gray> ";

        placeholderRegistry.setGlobal("prefix", prefix);
        placeholderRegistry.setGlobal("version", plugin.getPluginMeta().getVersion());
        placeholderRegistry.setGlobal("server_version", plugin.getServer().getVersion());
    }

    /**
     * Parses a raw MiniMessage string with placeholder resolvers.
     *
     * @param input     MiniMessage format string
     * @param resolvers Custom tag resolvers
     * @return Formatted Component
     */
    public Component parseRaw(String input, TagResolver... resolvers) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        TagResolver combined = placeholderRegistry.buildResolver(resolvers);
        return miniMessage.deserialize(input, combined);
    }

    /**
     * Retrieves a message template by key from messages.yml and parses it.
     *
     * @param messageKey Key in messages.yml
     * @param resolvers  Custom tag resolvers
     * @return Formatted Component
     */
    public Component parse(String messageKey, TagResolver... resolvers) {
        ConfigFile config = plugin.getConfigurationService().getMessagesConfig();
        String raw = config != null ? config.getString(messageKey, "<red>Missing message: " + messageKey + "</red>") : "<red>Missing message: " + messageKey + "</red>";
        return parseRaw(raw, resolvers);
    }

    /**
     * Retrieves a list of message templates by key from messages.yml and parses each line.
     *
     * @param messageKey Key in messages.yml
     * @param resolvers  Custom tag resolvers
     * @return List of formatted Components
     */
    public List<Component> parseList(String messageKey, TagResolver... resolvers) {
        ConfigFile config = plugin.getConfigurationService().getMessagesConfig();
        List<Component> components = new ArrayList<>();
        if (config != null) {
            List<String> lines = config.getStringList(messageKey);
            for (String line : lines) {
                components.add(parseRaw(line, resolvers));
            }
        }
        return components;
    }

    /**
     * Sends a formatted message to an Adventure Audience.
     *
     * @param audience   Target audience (player, console, etc.)
     * @param messageKey Key in messages.yml
     * @param resolvers  Custom tag resolvers
     */
    public void send(Audience audience, String messageKey, TagResolver... resolvers) {
        if (audience == null) {
            return;
        }
        audience.sendMessage(parse(messageKey, resolvers));
    }

    /**
     * Sends a formatted message to a Bukkit CommandSender.
     *
     * @param sender     Command sender
     * @param messageKey Key in messages.yml
     * @param resolvers  Custom tag resolvers
     */
    public void send(CommandSender sender, String messageKey, TagResolver... resolvers) {
        if (sender == null) {
            return;
        }
        if (sender instanceof Audience audience) {
            send(audience, messageKey, resolvers);
        } else {
            // Spigot fallback
            sender.sendMessage(miniMessage.stripTags(plugin.getConfigurationService().getMessagesConfig().getString(messageKey, messageKey)));
        }
    }

    /**
     * Sends a raw MiniMessage string to an Adventure Audience.
     *
     * @param audience  Target audience
     * @param rawText   MiniMessage format string
     * @param resolvers Custom tag resolvers
     */
    public void sendRaw(Audience audience, String rawText, TagResolver... resolvers) {
        if (audience == null) {
            return;
        }
        audience.sendMessage(parseRaw(rawText, resolvers));
    }

    /**
     * Sends a raw MiniMessage string to a Bukkit CommandSender.
     *
     * @param sender    Command sender
     * @param rawText   MiniMessage format string
     * @param resolvers Custom tag resolvers
     */
    public void sendRaw(CommandSender sender, String rawText, TagResolver... resolvers) {
        if (sender == null) {
            return;
        }
        if (sender instanceof Audience audience) {
            sendRaw(audience, rawText, resolvers);
        } else {
            sender.sendMessage(miniMessage.stripTags(rawText));
        }
    }

    /**
     * Broadcasts a message to the entire server.
     *
     * @param messageKey Key in messages.yml
     * @param resolvers  Custom tag resolvers
     */
    public void broadcast(String messageKey, TagResolver... resolvers) {
        plugin.getServer().sendMessage(parse(messageKey, resolvers));
    }

    public PlaceholderRegistry getPlaceholderRegistry() {
        return placeholderRegistry;
    }

    public MiniMessage getMiniMessage() {
        return miniMessage;
    }
}
