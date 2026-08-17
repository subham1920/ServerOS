package net.serveros.core.command;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;

/**
 * Encapsulates the execution context of a command including arguments, sender metadata, and reply helpers.
 */
public class CommandContext {

    private final ServerOSPlugin plugin;
    private final CommandSender sender;
    private final String label;
    private final String[] args;

    public CommandContext(ServerOSPlugin plugin, CommandSender sender, String label, String[] args) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.sender = Objects.requireNonNull(sender, "sender cannot be null");
        this.label = Objects.requireNonNull(label, "label cannot be null");
        this.args = args != null ? args : new String[0];
    }

    public boolean isPlayer() {
        return sender instanceof Player;
    }

    public Player getPlayer() {
        return isPlayer() ? (Player) sender : null;
    }

    public CommandSender getSender() {
        return sender;
    }

    public String getLabel() {
        return label;
    }

    public String[] getArgs() {
        return args;
    }

    public int getArgCount() {
        return args.length;
    }

    public String getArg(int index, String def) {
        if (index >= 0 && index < args.length) {
            return args[index];
        }
        return def;
    }

    public int getInt(int index, int def) {
        String val = getArg(index, null);
        if (val == null) {
            return def;
        }
        try {
            return Integer.parseInt(val);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public double getDouble(int index, double def) {
        String val = getArg(index, null);
        if (val == null) {
            return def;
        }
        try {
            return Double.parseDouble(val);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public boolean hasPermission(String permission) {
        return plugin.getPermissionService().hasPermission(sender, permission);
    }

    public String getArgsAsString(int startIndex) {
        if (startIndex >= args.length) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = startIndex; i < args.length; i++) {
            if (sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(args[i]);
        }
        return sb.toString();
    }

    public void reply(String messageKey, TagResolver... resolvers) {
        plugin.getMessageService().send(sender, messageKey, resolvers);
    }

    public void replyRaw(String rawMiniMessage, TagResolver... resolvers) {
        plugin.getMessageService().sendRaw(sender, rawMiniMessage, resolvers);
    }

    public ServerOSPlugin getPlugin() {
        return plugin;
    }
}
