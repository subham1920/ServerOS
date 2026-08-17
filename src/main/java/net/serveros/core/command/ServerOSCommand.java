package net.serveros.core.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.MessageKey;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.TextUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Base command class providing subcommand handling, permission enforcement, cooldowns, and tab completion.
 */
public abstract class ServerOSCommand extends Command {

    protected final ServerOSPlugin plugin;
    private final Map<String, ServerOSCommand> subcommands = new HashMap<>();

    private boolean playerOnly = false;
    private boolean consoleOnly = false;
    private double cooldownSeconds = 0.0;

    protected ServerOSCommand(ServerOSPlugin plugin, String name, String description, String usage, List<String> aliases) {
        this(plugin, name, description, usage, aliases, null, false);
    }

    @SuppressWarnings("this-escape")
    protected ServerOSCommand(ServerOSPlugin plugin, String name, String description, String usage, List<String> aliases, String permission, boolean playerOnly) {
        super(name, description, usage, aliases != null ? aliases : Collections.emptyList());
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        if (permission != null && !permission.isBlank()) {
            setPermission(permission);
        }
        this.playerOnly = playerOnly;
    }

    public void registerSubcommand(ServerOSCommand subcommand) {
        subcommands.put(subcommand.getName().toLowerCase(), subcommand);
        for (String alias : subcommand.getAliases()) {
            subcommands.put(alias.toLowerCase(), subcommand);
        }
    }

    public void setPlayerOnly(boolean playerOnly) {
        this.playerOnly = playerOnly;
    }

    public void setConsoleOnly(boolean consoleOnly) {
        this.consoleOnly = consoleOnly;
    }

    public void setCooldownSeconds(double cooldownSeconds) {
        this.cooldownSeconds = cooldownSeconds;
    }

    public ServerOSPlugin getPlugin() {
        return plugin;
    }

    @Override
    public boolean execute(CommandSender sender, String commandLabel, String[] args) {
        CommandContext context = new CommandContext(plugin, sender, commandLabel, args);

        // Permission check
        if (getPermission() != null && !getPermission().isBlank() && !context.hasPermission(getPermission())) {
            context.reply(MessageKey.NO_PERMISSION);
            return true;
        }

        // Player only check
        if (playerOnly && !context.isPlayer()) {
            context.reply(MessageKey.PLAYER_ONLY);
            return true;
        }

        // Console only check
        if (consoleOnly && context.isPlayer()) {
            context.reply(MessageKey.CONSOLE_ONLY);
            return true;
        }

        // Subcommand execution
        if (args.length > 0) {
            String subName = args[0].toLowerCase();
            ServerOSCommand subcommand = subcommands.get(subName);
            if (subcommand != null) {
                String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
                return subcommand.execute(sender, subName, subArgs);
            }
        }

        // Cooldown enforcement
        if (cooldownSeconds > 0.0 && context.isPlayer()) {
            Player player = context.getPlayer();
            String category = "command:" + getName().toLowerCase();
            if (plugin.getCooldownService().isOnCooldown(category, player.getUniqueId())) {
                double remaining = plugin.getCooldownService().getRemainingSeconds(category, player.getUniqueId());
                context.reply(MessageKey.COMMAND_COOLDOWN, PlaceholderRegistry.of("seconds", TextUtils.formatDurationSeconds(remaining)));
                return true;
            }
            // Set cooldown
            plugin.getCooldownService().setCooldownSeconds(category, player.getUniqueId(), cooldownSeconds);
        }

        return handle(context);
    }

    /**
     * Executes the main command logic.
     *
     * @param context Command context
     * @return true if command executed successfully
     */
    protected abstract boolean handle(CommandContext context);

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) {
        if (getPermission() != null && !getPermission().isBlank() && !plugin.getPermissionService().hasPermission(sender, getPermission())) {
            return Collections.emptyList();
        }

        if (args.length == 1 && !subcommands.isEmpty()) {
            String search = args[0].toLowerCase();
            List<String> matched = new ArrayList<>();
            for (Map.Entry<String, ServerOSCommand> entry : subcommands.entrySet()) {
                if (entry.getKey().startsWith(search)) {
                    String perm = entry.getValue().getPermission();
                    if (perm == null || perm.isBlank() || plugin.getPermissionService().hasPermission(sender, perm)) {
                        matched.add(entry.getKey());
                    }
                }
            }
            return matched;
        }

        if (args.length > 1 && !subcommands.isEmpty()) {
            String subName = args[0].toLowerCase();
            ServerOSCommand subcommand = subcommands.get(subName);
            if (subcommand != null) {
                String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
                return subcommand.tabComplete(sender, subName, subArgs);
            }
        }

        CommandContext context = new CommandContext(plugin, sender, alias, args);
        return handleTabComplete(context);
    }

    /**
     * Custom tab completion hook for subclasses.
     *
     * @param context Command context
     * @return List of completions
     */
    protected List<String> handleTabComplete(CommandContext context) {
        return Collections.emptyList();
    }

    public Map<String, ServerOSCommand> getSubcommands() {
        return Collections.unmodifiableMap(subcommands);
    }
}
