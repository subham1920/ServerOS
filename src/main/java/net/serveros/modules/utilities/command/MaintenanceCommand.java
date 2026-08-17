package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.utilities.gui.MaintenanceSettingsGui;
import net.serveros.modules.utilities.model.MaintenanceState;
import net.serveros.modules.utilities.service.MaintenanceService;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;

/**
 * Command managing server maintenance mode status (/maintenance).
 */
public class MaintenanceCommand extends ServerOSCommand {

    private final MaintenanceService maintenanceService;
    private final MaintenanceSettingsGui maintenanceGui;

    public MaintenanceCommand(ServerOSPlugin plugin, MaintenanceService maintenanceService, MaintenanceSettingsGui maintenanceGui) {
        super(
                plugin,
                "maintenance",
                "Manages server maintenance mode",
                "/maintenance <on|off|toggle|status|gui> [reason]",
                List.of("maint", "lockdown"),
                "serveros.utilities.maintenance",
                false
        );
        this.maintenanceService = Objects.requireNonNull(maintenanceService, "maintenanceService cannot be null");
        this.maintenanceGui = Objects.requireNonNull(maintenanceGui, "maintenanceGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String[] args = context.getArgs();

        if (args.length == 0) {
            if (context.isPlayer()) {
                maintenanceGui.open(context.getPlayer());
            } else {
                context.replyRaw("<gray>Usage: <white>/maintenance <on|off|toggle|status> [reason]</white></gray>");
            }
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "on", "enable" -> {
                String reason = extractReason(args, 1, "Scheduled system maintenance");
                maintenanceService.setMaintenance(true, reason, context.getSender()).thenRun(() -> {
                    context.replyRaw("<red><bold>Server maintenance mode has been ENABLED.</bold></red> <gray>(Reason: " + reason + ")</gray>");
                });
            }
            case "off", "disable" -> {
                maintenanceService.setMaintenance(false, maintenanceService.getState().reason(), context.getSender()).thenRun(() -> {
                    context.replyRaw("<green><bold>Server maintenance mode has been DISABLED.</bold></green>");
                });
            }
            case "toggle" -> {
                boolean next = !maintenanceService.isMaintenanceEnabled();
                String reason = extractReason(args, 1, maintenanceService.getState().reason());
                maintenanceService.setMaintenance(next, reason, context.getSender()).thenRun(() -> {
                    context.replyRaw(next ? "<red><bold>Server maintenance mode has been ENABLED.</bold></red>" : "<green><bold>Server maintenance mode has been DISABLED.</bold></green>");
                });
            }
            case "status" -> {
                MaintenanceState state = maintenanceService.getState();
                context.replyRaw("<dark_gray>========== [ <gradient:#00c6ff:#0072ff><bold>Maintenance Status</bold></gradient> ] ==========</dark_gray>");
                context.replyRaw("<gray>• Status: " + (state.enabled() ? "<red><bold>ACTIVE (Logins Blocked)</bold></red>" : "<green><bold>INACTIVE (Public Access)</bold></green>") + "</gray>");
                context.replyRaw("<gray>• Reason: <white>" + state.reason() + "</white></gray>");
                context.replyRaw("<gray>• Last Modified By: <yellow>" + state.actorName() + "</yellow></gray>");
                context.replyRaw("<dark_gray>====================================================</dark_gray>");
            }
            case "gui" -> {
                if (context.isPlayer()) {
                    maintenanceGui.open(context.getPlayer());
                } else {
                    context.replyRaw("<red>GUI can only be opened by a player.</red>");
                }
            }
            default -> context.replyRaw("<red>Unknown subcommand. Use on, off, toggle, status, or gui.</red>");
        }

        return true;
    }

    private String extractReason(String[] args, int startIndex, String fallback) {
        if (args.length > startIndex) {
            StringBuilder sb = new StringBuilder();
            for (int i = startIndex; i < args.length; i++) {
                if (!sb.isEmpty()) sb.append(" ");
                sb.append(args[i]);
            }
            return sb.toString();
        }
        return fallback;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        String[] args = context.getArgs();
        if (args.length == 1) {
            return List.of("on", "off", "toggle", "status", "gui");
        }
        return List.of();
    }
}
