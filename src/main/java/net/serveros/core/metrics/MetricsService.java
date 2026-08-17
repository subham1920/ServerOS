package net.serveros.core.metrics;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.core.logging.ServerOSLogger;
import org.bstats.bukkit.Metrics;
import org.bstats.charts.SimplePie;
import org.bstats.charts.SingleLineChart;

import java.util.Objects;

/**
 * Anonymous aggregate metrics integration using bStats.
 */
public class MetricsService {

    // ServerOS bStats Plugin ID (Reserved placeholder)
    private static final int BSTATS_PLUGIN_ID = 21980;

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private Metrics metrics;

    public MetricsService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Metrics");
    }

    public void init() {
        boolean enabled = plugin.getConfigurationService().getMainConfig().getBoolean("serveros.metrics.enabled", true);
        if (!enabled) {
            logger.info("bStats metrics disabled in config.yml.");
            return;
        }

        try {
            this.metrics = new Metrics(plugin, BSTATS_PLUGIN_ID);

            // Storage Backend Pie Chart
            metrics.addCustomChart(new SimplePie("storage_backend", () ->
                    plugin.getStorageService().getActiveProvider().getType().name()
            ));

            // Platform Pie Chart
            metrics.addCustomChart(new SimplePie("platform_type", () ->
                    plugin.isPaper() ? "Paper" : "Spigot"
            ));

            // Active Modules Count Line Chart
            metrics.addCustomChart(new SingleLineChart("enabled_modules", () ->
                    (int) plugin.getModuleManager().getModules().stream()
                            .filter(m -> m.getState() == ModuleState.ENABLED)
                            .count()
            ));

            // LuckPerms Integration Pie Chart
            metrics.addCustomChart(new SimplePie("luckperms_hooked", () ->
                    plugin.getIntegrationService().isIntegrationHooked("luckperms") ? "Yes" : "No"
            ));

            // Vault Integration Pie Chart
            metrics.addCustomChart(new SimplePie("vault_hooked", () ->
                    plugin.getIntegrationService().isIntegrationHooked("vault") ? "Yes" : "No"
            ));

            logger.debug("bStats metrics initialized successfully.");
        } catch (Exception e) {
            logger.warn("Could not initialize bStats metrics: " + e.getMessage());
        }
    }

    public void shutdown() {
        this.metrics = null;
    }
}
