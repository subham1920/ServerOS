package net.serveros.modules.tablist.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.tablist.gui.TablistSettingsGui;
import net.serveros.modules.tablist.model.TablistConfig;
import net.serveros.modules.tablist.service.TablistService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /tablist} and {@code /tab}.
 */
public class TablistCommand extends ServerOSCommand {

    private final TablistService tablistService;

    public TablistCommand(ServerOSPlugin plugin, TablistService tablistService) {
        super(
                plugin,
                "tablist",
                "Administrative command for managing and previewing the Tablist module",
                "/tablist [reload|preview|debug|gui]",
                List.of("tab"),
                "serveros.tablist.use",
                false
        );
        this.tablistService = Objects.requireNonNull(tablistService, "tablistService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0 || context.getArg(0, "").equalsIgnoreCase("gui")) {
            if (context.isPlayer()) {
                new TablistSettingsGui(getPlugin(), tablistService).open(context.getPlayer());
                return true;
            }
            getPlugin().getMessageService().send(context.getSender(), "tablist.usage");
            return true;
        }

        String sub = context.getArg(0, "").toLowerCase();
        switch (sub) {
            case "reload" -> {
                if (!context.getSender().hasPermission("serveros.tablist.admin")) {
                    getPlugin().getMessageService().send(context.getSender(), "core.no-permission");
                    return true;
                }
                ConfigFile config = getPlugin().getConfigurationService().getModuleConfig("tablist");
                if (config != null) {
                    config.reload();
                    tablistService.setConfig(TablistConfig.loadFrom(config));
                }
                getPlugin().getMessageService().send(context.getSender(), "tablist.reload.success");
                return true;
            }
            case "preview" -> {
                if (!context.getSender().hasPermission("serveros.tablist.preview")) {
                    getPlugin().getMessageService().send(context.getSender(), "core.no-permission");
                    return true;
                }
                if (context.isPlayer()) {
                    tablistService.updatePlayer(context.getPlayer());
                    getPlugin().getMessageService().send(context.getPlayer(), "tablist.preview.sent");
                } else {
                    getPlugin().getMessageService().send(context.getSender(), "tablist.preview.console-not-supported");
                }
                return true;
            }
            case "debug" -> {
                if (!context.getSender().hasPermission("serveros.tablist.admin")) {
                    getPlugin().getMessageService().send(context.getSender(), "core.no-permission");
                    return true;
                }
                TablistConfig cfg = tablistService.getConfig();
                int online = getPlugin().getServer() != null ? getPlugin().getServer().getOnlinePlayers().size() : 0;
                getPlugin().getMessageService().send(context.getSender(), "tablist.debug.info",
                        PlaceholderRegistry.of("enabled", String.valueOf(cfg.enabled())),
                        PlaceholderRegistry.of("sort_mode", cfg.sortMode().name()),
                        PlaceholderRegistry.of("tps", tablistService.getCachedTps()),
                        PlaceholderRegistry.of("online", String.valueOf(online))
                );
                return true;
            }
            default -> {
                getPlugin().getMessageService().send(context.getSender(), "tablist.usage");
                return true;
            }
        }
    }

    public List<String> onTabComplete(CommandContext context) {
        if (context.getArgCount() == 1) {
            return List.of("gui", "reload", "preview", "debug");
        }
        return Collections.emptyList();
    }
}
