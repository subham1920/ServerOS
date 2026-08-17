package net.serveros.core.command;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.api.module.ServerOSModule;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.MessageKey;
import net.serveros.core.message.PlaceholderRegistry;

import java.util.Collection;
import java.util.List;

/**
 * Master command handler for {@code /serveros} and its administrative subcommands.
 */
public class ServerOSMasterCommand extends ServerOSCommand {

    public ServerOSMasterCommand(ServerOSPlugin plugin) {
        super(plugin, "serveros", "Main ServerOS administration command", "/serveros <help|reload|version|modules|info|debug>", List.of("sos"));
        setPermission("serveros.admin");

        registerSubcommand(new HelpSubcommand(plugin));
        registerSubcommand(new ReloadSubcommand(plugin));
        registerSubcommand(new VersionSubcommand(plugin));
        registerSubcommand(new ModulesSubcommand(plugin));
        registerSubcommand(new InfoSubcommand(plugin));
        registerSubcommand(new DebugSubcommand(plugin));
    }

    @Override
    protected boolean handle(CommandContext context) {
        return new HelpSubcommand(plugin).handle(context);
    }

    private static class HelpSubcommand extends ServerOSCommand {
        HelpSubcommand(ServerOSPlugin plugin) {
            super(plugin, "help", "Displays ServerOS help", "/serveros help", List.of("?"));
            setPermission("serveros.admin");
        }

        @Override
        protected boolean handle(CommandContext context) {
            context.replyRaw("<dark_gray>========== [ <gradient:#00c6ff:#0072ff><bold>ServerOS Commands</bold></gradient> ] ==========</dark_gray>");
            context.replyRaw("<gray>• <yellow>/serveros reload</yellow> - Reload configuration files and modules</gray>");
            context.replyRaw("<gray>• <yellow>/serveros version</yellow> - Display version and environment information</gray>");
            context.replyRaw("<gray>• <yellow>/serveros modules</yellow> - List modules and their lifecycle states</gray>");
            context.replyRaw("<gray>• <yellow>/serveros info</yellow> - Display system diagnostic summary</gray>");
            context.replyRaw("<gray>• <yellow>/serveros debug</yellow> - Toggle verbose debug logging</gray>");
            context.replyRaw("<dark_gray>====================================================</dark_gray>");
            return true;
        }
    }

    private static class ReloadSubcommand extends ServerOSCommand {
        ReloadSubcommand(ServerOSPlugin plugin) {
            super(plugin, "reload", "Reloads ServerOS configurations and modules", "/serveros reload", List.of("rl"));
            setPermission("serveros.reload");
        }

        @Override
        protected boolean handle(CommandContext context) {
            context.reply(MessageKey.RELOAD_STARTED);
            try {
                long time = plugin.reload();
                context.reply(MessageKey.RELOAD_SUCCESS, PlaceholderRegistry.of("time", time));
            } catch (Exception e) {
                context.reply(MessageKey.RELOAD_FAILED, PlaceholderRegistry.of("error", e.getMessage()));
            }
            return true;
        }
    }

    private static class VersionSubcommand extends ServerOSCommand {
        VersionSubcommand(ServerOSPlugin plugin) {
            super(plugin, "version", "Displays ServerOS version", "/serveros version", List.of("v", "ver"));
            setPermission("serveros.info");
        }

        @Override
        protected boolean handle(CommandContext context) {
            String platform = plugin.isPaper() ? "Paper" : "Spigot";
            context.reply(MessageKey.VERSION,
                    PlaceholderRegistry.of("version", plugin.getPluginMeta().getVersion()),
                    PlaceholderRegistry.of("platform", platform),
                    PlaceholderRegistry.of("server_version", plugin.getServer().getVersion())
            );
            return true;
        }
    }

    private static class ModulesSubcommand extends ServerOSCommand {
        ModulesSubcommand(ServerOSPlugin plugin) {
            super(plugin, "modules", "Lists ServerOS modules", "/serveros modules", List.of("mods"));
            setPermission("serveros.modules.manage");
        }

        @Override
        protected boolean handle(CommandContext context) {
            Collection<ServerOSModule> modules = plugin.getModuleManager().getModules();
            context.reply(MessageKey.MODULE_LIST_HEADER, PlaceholderRegistry.of("count", modules.size()));

            for (ServerOSModule module : modules) {
                String statusTag;
                if (module.getState() == ModuleState.ENABLED) {
                    statusTag = "<green>ENABLED</green>";
                } else if (module.getState() == ModuleState.FAILED) {
                    statusTag = "<dark_red>FAILED</dark_red>";
                } else {
                    statusTag = "<red>DISABLED</red>";
                }

                context.reply(MessageKey.MODULE_ENTRY,
                        PlaceholderRegistry.of("name", module.getDisplayName()),
                        PlaceholderRegistry.of("id", module.getId()),
                        PlaceholderRegistry.of("status", statusTag)
                );
            }
            return true;
        }
    }

    private static class InfoSubcommand extends ServerOSCommand {
        InfoSubcommand(ServerOSPlugin plugin) {
            super(plugin, "info", "Displays system diagnostic info", "/serveros info", List.of("diag"));
            setPermission("serveros.info");
        }

        @Override
        protected boolean handle(CommandContext context) {
            String platform = plugin.isPaper() ? "Paper" : "Spigot";
            long enabledMods = plugin.getModuleManager().getModules().stream()
                    .filter(m -> m.getState() == ModuleState.ENABLED)
                    .count();
            int totalMods = plugin.getModuleManager().getModules().size();

            boolean lp = plugin.getIntegrationService().isIntegrationHooked("luckperms");
            boolean vault = plugin.getIntegrationService().isIntegrationHooked("vault");

            context.replyRaw("<dark_gray>==================== [ <gradient:#00c6ff:#0072ff><bold>ServerOS Diagnostic Info</bold></gradient> ] ====================</dark_gray>");
            context.replyRaw("<gray>• Version: <white>" + plugin.getPluginMeta().getVersion() + "</white></gray>");
            context.replyRaw("<gray>• Platform: <white>" + platform + "</white> (" + plugin.getServer().getVersion() + ")</gray>");
            context.replyRaw("<gray>• Java Version: <white>" + System.getProperty("java.version") + "</white></gray>");
            context.replyRaw("<gray>• Storage Backend: <white>" + plugin.getStorageService().getActiveProvider().getType().name() + "</white></gray>");
            context.replyRaw("<gray>• Active Modules: <white>" + enabledMods + "/" + totalMods + "</white></gray>");
            context.replyRaw("<gray>• LuckPerms Integration: " + (lp ? "<green>Hooked</green>" : "<red>Not Detected</red>") + "</gray>");
            context.replyRaw("<gray>• Vault Integration: " + (vault ? "<green>Hooked</green>" : "<red>Not Detected</red>") + "</gray>");
            context.replyRaw("<dark_gray>========================================================================</dark_gray>");
            return true;
        }
    }

    private static class DebugSubcommand extends ServerOSCommand {
        DebugSubcommand(ServerOSPlugin plugin) {
            super(plugin, "debug", "Toggles debug logging", "/serveros debug", List.of());
            setPermission("serveros.debug");
        }

        @Override
        protected boolean handle(CommandContext context) {
            boolean current = ServerOSLogger.isDebugEnabled();
            boolean updated = !current;
            ServerOSLogger.setDebugEnabled(updated);
            plugin.getConfigurationService().getMainConfig().set("serveros.debug", updated);
            plugin.getConfigurationService().getMainConfig().save();

            String statusStr = updated ? "<green>ENABLED</green>" : "<red>DISABLED</red>";
            context.reply(MessageKey.DEBUG_TOGGLED, PlaceholderRegistry.of("status", statusStr));
            return true;
        }
    }
}
