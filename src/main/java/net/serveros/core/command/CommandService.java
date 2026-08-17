package net.serveros.core.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import org.bukkit.command.CommandMap;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing dynamic command registration into the server's CommandMap.
 */
public class CommandService {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private final Map<String, ServerOSCommand> registeredCommands = new ConcurrentHashMap<>();

    public CommandService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("CommandService");
    }

    /**
     * Registers a ServerOSCommand dynamically into Bukkit's CommandMap.
     *
     * @param command Command to register
     */
    public void registerCommand(ServerOSCommand command) {
        Objects.requireNonNull(command, "command cannot be null");
        CommandMap commandMap = plugin.getServer().getCommandMap();
        commandMap.register("serveros", command);
        registeredCommands.put(command.getName().toLowerCase(), command);
        logger.debug("Registered command: /" + command.getName());
    }

    /**
     * Unregisters all dynamically registered commands.
     */
    public void unregisterAll() {
        CommandMap commandMap = plugin.getServer().getCommandMap();
        for (ServerOSCommand command : registeredCommands.values()) {
            command.unregister(commandMap);
        }
        registeredCommands.clear();
    }

    public Map<String, ServerOSCommand> getRegisteredCommands() {
        return registeredCommands;
    }
}
