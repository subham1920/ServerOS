package net.serveros.modules.playergui.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.playergui.gui.PlayerHubGui;
import net.serveros.modules.playergui.service.PlayerHubIntegrationService;
import net.serveros.modules.playergui.service.PlayerHubSectionRegistry;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Main command for the ServerOS Player GUI module.
 * Provides /menu (and aliases: /server, /servermenu, /playergui, /hub) for players,
 * along with administrative /menu debug and /menu reload subcommands.
 */
public class MenuCommand extends ServerOSCommand {

    private final PlayerHubGui playerHubGui;
    private final PlayerHubIntegrationService integrationService;
    private final PlayerHubSectionRegistry sectionRegistry;

    public MenuCommand(
            ServerOSPlugin plugin,
            PlayerHubGui playerHubGui,
            PlayerHubIntegrationService integrationService,
            PlayerHubSectionRegistry sectionRegistry
    ) {
        super(
                plugin,
                "menu",
                "Opens the ServerOS Player Hub menu.",
                "/menu [debug|reload]",
                List.of("server", "servermenu", "playergui", "hub"),
                "serveros.playergui.use",
                false
        );
        this.playerHubGui = Objects.requireNonNull(playerHubGui, "playerHubGui cannot be null");
        this.integrationService = Objects.requireNonNull(integrationService, "integrationService cannot be null");
        this.sectionRegistry = Objects.requireNonNull(sectionRegistry, "sectionRegistry cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        CommandSender sender = context.getSender();
        String[] args = context.getArgs();

        if (args.length > 0) {
            String sub = args[0].toLowerCase();
            if (sub.equals("debug")) {
                return handleDebug(sender);
            } else if (sub.equals("reload")) {
                return handleReload(sender);
            }
        }

        if (!context.isPlayer()) {
            sender.sendMessage(plugin.getMessageService().parse("<red>This command can only be executed by a player in-game.</red>"));
            return true;
        }

        Player player = context.getPlayer();
        playerHubGui.open(player);
        return true;
    }

    private boolean handleDebug(CommandSender sender) {
        if (!sender.hasPermission("serveros.playergui.admin")) {
            sender.sendMessage(plugin.getMessageService().parse("<red>You do not have permission to execute diagnostic commands.</red>"));
            return true;
        }

        sender.sendMessage(plugin.getMessageService().parse("<dark_gray>==================== [ <gradient:#00c6ff:#0072ff><bold>ServerOS Player Hub Diagnostics</bold></gradient> ] ====================</dark_gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• Module Status: <green>ACTIVE</green></gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• Homes Module: " + formatModuleStatus("homes") + "</gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• Warps Module: " + formatModuleStatus("warps") + "</gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• Spawn Module: " + formatModuleStatus("spawn") + "</gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• TPA Module: " + formatModuleStatus("tpa") + "</gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• Chat Module: " + formatModuleStatus("chat") + "</gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• Ranks Module: " + formatModuleStatus("ranks") + "</gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• Scoreboard Module: " + formatModuleStatus("scoreboard") + "</gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<gray>• Registered Custom Sections: <white>" + sectionRegistry.getAllSections().size() + "</white></gray>"));
        sender.sendMessage(plugin.getMessageService().parse("<dark_gray>========================================================================</dark_gray>"));
        return true;
    }

    private boolean handleReload(CommandSender sender) {
        if (!sender.hasPermission("serveros.playergui.admin")) {
            sender.sendMessage(plugin.getMessageService().parse("<red>You do not have permission to reload the Player GUI module.</red>"));
            return true;
        }

        plugin.getConfigurationService().getModuleConfig("player-gui").reload();
        sender.sendMessage(plugin.getMessageService().parse("<green>Player GUI module configuration reloaded successfully.</green>"));
        return true;
    }

    private String formatModuleStatus(String moduleId) {
        return integrationService.isModuleEnabled(moduleId)
                ? "<green>ENABLED</green>"
                : "<red>DISABLED</red>";
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        CommandSender sender = context.getSender();
        String[] args = context.getArgs();

        if (args.length == 1 && sender.hasPermission("serveros.playergui.admin")) {
            List<String> completions = new ArrayList<>();
            String input = args[0].toLowerCase();
            if ("debug".startsWith(input)) completions.add("debug");
            if ("reload".startsWith(input)) completions.add("reload");
            return completions;
        }
        return List.of();
    }
}
