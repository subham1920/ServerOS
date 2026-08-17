package net.serveros.modules.scoreboard.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.scoreboard.gui.ScoreboardSettingsGui;
import net.serveros.modules.scoreboard.model.ScoreboardConfig;
import net.serveros.modules.scoreboard.service.ScoreboardService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /scoreboard} and {@code /sb}.
 */
public class ScoreboardCommand extends ServerOSCommand {

    private final ScoreboardService scoreboardService;

    public ScoreboardCommand(ServerOSPlugin plugin, ScoreboardService scoreboardService) {
        super(
                plugin,
                "scoreboard",
                "Administrative and user command for managing sidebar scoreboards",
                "/scoreboard [toggle|reload|preview|debug|gui]",
                List.of("sb", "sidebar"),
                "serveros.scoreboard.use",
                false
        );
        this.scoreboardService = Objects.requireNonNull(scoreboardService, "scoreboardService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0 || context.getArg(0, "").equalsIgnoreCase("gui")) {
            if (context.isPlayer()) {
                new ScoreboardSettingsGui(getPlugin(), scoreboardService).open(context.getPlayer());
                return true;
            }
            getPlugin().getMessageService().send(context.getSender(), "scoreboard.usage");
            return true;
        }

        String sub = context.getArg(0, "").toLowerCase();
        switch (sub) {
            case "toggle" -> {
                if (!context.isPlayer()) {
                    getPlugin().getMessageService().send(context.getSender(), "general.player-only");
                    return true;
                }
                Player player = context.getPlayer();
                scoreboardService.toggleScoreboard(player);
                boolean enabled = scoreboardService.getPreferenceService().isScoreboardEnabled(player.getUniqueId());
                getPlugin().getMessageService().send(player, "scoreboard.toggle.feedback",
                        PlaceholderRegistry.of("state", enabled ? "enabled" : "disabled"));
                return true;
            }
            case "reload" -> {
                if (!context.getSender().hasPermission("serveros.scoreboard.admin")) {
                    getPlugin().getMessageService().send(context.getSender(), "core.no-permission");
                    return true;
                }
                ConfigFile config = getPlugin().getConfigurationService().getModuleConfig("scoreboard");
                if (config != null) {
                    config.reload();
                    scoreboardService.setConfig(ScoreboardConfig.loadFrom(config));
                }
                getPlugin().getMessageService().send(context.getSender(), "scoreboard.reload.success");
                return true;
            }
            case "preview" -> {
                if (!context.getSender().hasPermission("serveros.scoreboard.preview")) {
                    getPlugin().getMessageService().send(context.getSender(), "core.no-permission");
                    return true;
                }
                if (context.isPlayer()) {
                    scoreboardService.updatePlayer(context.getPlayer(), true);
                    getPlugin().getMessageService().send(context.getPlayer(), "scoreboard.preview.sent");
                } else {
                    getPlugin().getMessageService().send(context.getSender(), "scoreboard.preview.console-not-supported");
                }
                return true;
            }
            case "debug" -> {
                if (!context.getSender().hasPermission("serveros.scoreboard.admin")) {
                    getPlugin().getMessageService().send(context.getSender(), "core.no-permission");
                    return true;
                }
                ScoreboardConfig cfg = scoreboardService.getConfig();
                int activeSessions = scoreboardService.getSessionManager().getActiveSessions().size();
                getPlugin().getMessageService().send(context.getSender(), "scoreboard.debug.info",
                        PlaceholderRegistry.of("enabled", String.valueOf(cfg.enabled())),
                        PlaceholderRegistry.of("ownership", cfg.ownershipMode().name()),
                        PlaceholderRegistry.of("sessions", String.valueOf(activeSessions)),
                        PlaceholderRegistry.of("tps", scoreboardService.getCachedTps()),
                        PlaceholderRegistry.of("mspt", scoreboardService.getCachedMspt())
                );
                return true;
            }
            default -> {
                getPlugin().getMessageService().send(context.getSender(), "scoreboard.usage");
                return true;
            }
        }
    }

    public List<String> onTabComplete(CommandContext context) {
        if (context.getArgCount() == 1) {
            return List.of("toggle", "gui", "reload", "preview", "debug");
        }
        return Collections.emptyList();
    }
}
