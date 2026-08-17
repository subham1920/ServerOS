package net.serveros.core.integration;

import net.serveros.ServerOSPlugin;
import net.serveros.core.integration.luckperms.LuckPermsIntegration;
import net.serveros.core.integration.vault.VaultIntegration;
import net.serveros.core.logging.ServerOSLogger;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Discovers, initializes, and provides access to external third-party integrations.
 */
public class IntegrationService {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private final Map<String, Integration> integrations = new ConcurrentHashMap<>();

    private LuckPermsIntegration luckPermsIntegration;
    private VaultIntegration vaultIntegration;

    public IntegrationService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Integrations");
    }

    public void init() {
        luckPermsIntegration = new LuckPermsIntegration(plugin);
        vaultIntegration = new VaultIntegration(plugin);

        registerIntegration(luckPermsIntegration);
        registerIntegration(vaultIntegration);

        for (Integration integration : integrations.values()) {
            if (integration.isAvailable()) {
                integration.initialize();
            }
        }
    }

    public void registerIntegration(Integration integration) {
        integrations.put(integration.getName().toLowerCase(), integration);
    }

    public void shutdown() {
        for (Integration integration : integrations.values()) {
            try {
                integration.shutdown();
            } catch (Exception e) {
                logger.warn("Error shutting down integration " + integration.getName() + ": " + e.getMessage());
            }
        }
        integrations.clear();
    }

    public LuckPermsIntegration getLuckPerms() {
        return luckPermsIntegration;
    }

    public VaultIntegration getVault() {
        return vaultIntegration;
    }

    public Map<String, Integration> getIntegrations() {
        return Collections.unmodifiableMap(integrations);
    }

    public boolean isIntegrationHooked(String name) {
        Integration integration = integrations.get(name.toLowerCase());
        return integration != null && integration.isHooked();
    }
}
