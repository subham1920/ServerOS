package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.BroadcastService;

import java.util.List;
import java.util.Objects;

/**
 * Command dispatching global announcements and alerts (/broadcast, /announce, /alert).
 */
public class BroadcastCommand extends ServerOSCommand {

    private final BroadcastService broadcastService;

    public BroadcastCommand(ServerOSPlugin plugin, BroadcastService broadcastService) {
        super(
                plugin,
                "broadcast",
                "Broadcasts a global message to all online players",
                "/broadcast <message>",
                List.of("announce", "alert", "bc"),
                "serveros.utilities.broadcast",
                false
        );
        this.broadcastService = Objects.requireNonNull(broadcastService, "broadcastService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String[] args = context.getArgs();
        if (args.length == 0) {
            context.replyRaw("<gray>Usage: <white>/broadcast <message></white></gray>");
            return true;
        }

        String rawMessage = String.join(" ", args);
        ConfigFile cfg = (plugin.getConfigurationService() != null) ? plugin.getConfigurationService().getModuleConfig("server-utilities") : null;
        ServerUtilityConfig config = ServerUtilityConfig.loadFrom(cfg);

        broadcastService.broadcast(context.getSender(), rawMessage, config);
        return true;
    }
}
