package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.utilities.gui.ServerDiagnosticsGui;
import net.serveros.modules.utilities.model.CheapDiagnosticsSnapshot;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import net.serveros.modules.utilities.service.DiagnosticsService;

import java.util.List;
import java.util.Objects;

/**
 * Command displaying server performance and runtime diagnostics (/diagnostics, /diag).
 */
public class DiagnosticsCommand extends ServerOSCommand {

    private final DiagnosticsService diagnosticsService;
    private final ServerDiagnosticsGui diagnosticsGui;

    public DiagnosticsCommand(ServerOSPlugin plugin, DiagnosticsService diagnosticsService, ServerDiagnosticsGui diagnosticsGui) {
        super(
                plugin,
                "diagnostics",
                "Displays server performance and runtime diagnostics",
                "/diagnostics [dump]",
                List.of("diag", "serverdiagnostics"),
                "serveros.utilities.diagnostics",
                false
        );
        this.diagnosticsService = Objects.requireNonNull(diagnosticsService, "diagnosticsService cannot be null");
        this.diagnosticsGui = Objects.requireNonNull(diagnosticsGui, "diagnosticsGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String[] args = context.getArgs();
        boolean forceText = (args.length > 0 && (args[0].equalsIgnoreCase("dump") || args[0].equalsIgnoreCase("text"))) || !context.isPlayer();

        if (!forceText) {
            diagnosticsGui.open(context.getPlayer(), false);
            return true;
        }

        ConfigFile cfg = (plugin.getConfigurationService() != null) ? plugin.getConfigurationService().getModuleConfig("server-utilities") : null;
        ServerUtilityConfig config = ServerUtilityConfig.loadFrom(cfg);
        CheapDiagnosticsSnapshot cheap = diagnosticsService.getCheapSnapshot(config);

        context.replyRaw("<dark_gray>==================== [ <gradient:#00c6ff:#0072ff><bold>Server Diagnostics</bold></gradient> ] ====================</dark_gray>");
        context.replyRaw("<gray>• Performance: <white>TPS 1m=" + String.format("%.2f", cheap.tps1m()) + ", 5m=" + String.format("%.2f", cheap.tps5m()) + ", 15m=" + String.format("%.2f", cheap.tps15m()) + "</white> | <yellow>MSPT=" + String.format("%.2f", cheap.mspt()) + "ms</yellow></gray>");
        context.replyRaw("<gray>• JVM Memory: <yellow>" + cheap.usedMemoryMb() + " MB</yellow> / <white>" + cheap.totalMemoryMb() + " MB</white> (Max: <white>" + cheap.maxMemoryMb() + " MB</white>)</gray>");
        context.replyRaw("<gray>• CPU / Runtime: <white>" + cheap.cpuCores() + " cores</white> (Java " + System.getProperty("java.version") + ")</gray>");
        context.replyRaw("<gray>• Players: <yellow>" + cheap.onlinePlayers() + "</yellow> / <white>" + cheap.maxPlayers() + "</white></gray>");
        context.replyRaw("<gray>• Modules: <green>" + cheap.enabledModules() + "</green> / <white>" + cheap.totalModules() + "</white> active</gray>");
        context.replyRaw("<gray>• Maintenance: " + (cheap.maintenanceActive() ? "<red><bold>ACTIVE</bold></red>" : "<green>Inactive</green>") + "</gray>");
        context.replyRaw("<gray>• Storage: <white>" + cheap.storageBackend() + "</white> | LP: " + (cheap.luckPermsHooked() ? "<green>Yes</green>" : "<red>No</red>") + " | Vault: " + (cheap.vaultHooked() ? "<green>Yes</green>" : "<red>No</red>") + "</gray>");
        context.replyRaw("<dark_gray>========================================================================</dark_gray>");

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        String[] args = context.getArgs();
        if (args.length == 1) {
            return List.of("dump", "text");
        }
        return List.of();
    }
}
