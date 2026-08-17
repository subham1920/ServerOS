package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.utilities.gui.RestartConfirmGui;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.ServerLifecycleService;

import java.util.List;
import java.util.Objects;

/**
 * Command scheduling, cancelling, and configuring server restarts and shutdowns.
 */
public class RestartCommand extends ServerOSCommand {

    private final ServerLifecycleService lifecycleService;
    private final RestartConfirmGui restartGui;

    public RestartCommand(ServerOSPlugin plugin, ServerLifecycleService lifecycleService, RestartConfirmGui restartGui) {
        super(
                plugin,
                "restartserver",
                "Schedules or cancels server restart / shutdown",
                "/restartserver [delaySeconds] [reason]",
                List.of("serverrestart", "shutdownserver", "cancelrestart"),
                "serveros.utilities.restart",
                false
        );
        this.lifecycleService = Objects.requireNonNull(lifecycleService, "lifecycleService cannot be null");
        this.restartGui = Objects.requireNonNull(restartGui, "restartGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String label = context.getLabel().toLowerCase();
        ConfigFile cfg = (plugin.getConfigurationService() != null) ? plugin.getConfigurationService().getModuleConfig("server-utilities") : null;
        ServerUtilityConfig config = ServerUtilityConfig.loadFrom(cfg);

        if (label.equals("cancelrestart")) {
            boolean cancelled = lifecycleService.cancel(context.getSender(), config);
            if (!cancelled) {
                context.replyRaw("<yellow>There is no server restart or shutdown currently scheduled.</yellow>");
            }
            return true;
        }

        String[] args = context.getArgs();
        boolean isRestart = !label.contains("shutdown");

        if (args.length == 0 && context.isPlayer()) {
            restartGui.open(context.getPlayer());
            return true;
        }

        int delaySeconds = config.defaultRestartDelaySeconds();
        String reason = "Admin initiated";

        if (args.length >= 1) {
            if (args[0].equalsIgnoreCase("cancel")) {
                boolean cancelled = lifecycleService.cancel(context.getSender(), config);
                if (!cancelled) {
                    context.replyRaw("<yellow>There is no server restart or shutdown currently scheduled.</yellow>");
                }
                return true;
            }

            try {
                delaySeconds = Integer.parseInt(args[0]);
            } catch (NumberFormatException ignored) {}
        }

        if (args.length >= 2) {
            StringBuilder sb = new StringBuilder();
            for (int i = 1; i < args.length; i++) {
                if (!sb.isEmpty()) sb.append(" ");
                sb.append(args[i]);
            }
            reason = sb.toString();
        }

        boolean scheduled = lifecycleService.schedule(delaySeconds, reason, context.getSender(), isRestart, config);
        if (!scheduled) {
            context.replyRaw("<red>A server restart or shutdown is already currently in progress. Use <white>/cancelrestart</white> first.</red>");
        }
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        String[] args = context.getArgs();
        if (args.length == 1) {
            return List.of("10", "30", "60", "120", "300", "cancel");
        }
        return List.of();
    }
}
