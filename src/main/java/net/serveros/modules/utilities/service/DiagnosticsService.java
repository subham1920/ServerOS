package net.serveros.modules.utilities.service;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.modules.utilities.model.CheapDiagnosticsSnapshot;
import net.serveros.modules.utilities.model.ExpensiveDiagnosticsSnapshot;
import net.serveros.modules.utilities.model.ServerUtilityConfig;
import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Service providing tiered performance diagnostic metric caching (cheap vs expensive).
 */
public class DiagnosticsService {

    private final ServerOSPlugin plugin;
    private final MaintenanceService maintenanceService;

    private final AtomicReference<CheapDiagnosticsSnapshot> cheapCache = new AtomicReference<>(null);
    private final AtomicReference<ExpensiveDiagnosticsSnapshot> expensiveCache = new AtomicReference<>(null);

    public DiagnosticsService(ServerOSPlugin plugin, MaintenanceService maintenanceService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.maintenanceService = Objects.requireNonNull(maintenanceService, "maintenanceService cannot be null");
    }

    public CheapDiagnosticsSnapshot getCheapSnapshot(ServerUtilityConfig config) {
        long now = System.currentTimeMillis();
        long cacheTtl = (config != null ? config.cheapDiagnosticsCacheSeconds() : 5) * 1000L;
        CheapDiagnosticsSnapshot current = cheapCache.get();

        if (current != null && (now - current.timestamp() < cacheTtl)) {
            return current;
        }

        double[] tpsArray = null;
        try {
            tpsArray = plugin.getServer().getTPS();
        } catch (Throwable ignored) {}

        double tps1m = (tpsArray != null && tpsArray.length > 0) ? Math.min(20.0, Math.max(0.0, tpsArray[0])) : 20.0;
        double tps5m = (tpsArray != null && tpsArray.length > 1) ? Math.min(20.0, Math.max(0.0, tpsArray[1])) : 20.0;
        double tps15m = (tpsArray != null && tpsArray.length > 2) ? Math.min(20.0, Math.max(0.0, tpsArray[2])) : 20.0;

        double mspt = 0.0;
        try {
            mspt = plugin.getServer().getAverageTickTime();
        } catch (Throwable ignored) {}

        Runtime rt = Runtime.getRuntime();
        long totalMem = rt.totalMemory() / (1024 * 1024);
        long freeMem = rt.freeMemory() / (1024 * 1024);
        long maxMem = rt.maxMemory() / (1024 * 1024);
        long usedMem = totalMem - freeMem;

        int cores = rt.availableProcessors();
        int online = plugin.getServer().getOnlinePlayers().size();
        int maxPlayers = plugin.getServer().getMaxPlayers();

        int enabledMods = 0;
        int totalMods = 0;
        if (plugin.getModuleManager() != null) {
            var modules = plugin.getModuleManager().getModules();
            totalMods = modules.size();
            enabledMods = (int) modules.stream().filter(m -> m.getState() == ModuleState.ENABLED).count();
        }

        String storageType = (plugin.getStorageService() != null && plugin.getStorageService().getActiveProvider() != null)
                ? plugin.getStorageService().getActiveProvider().getType().name()
                : "UNKNOWN";

        boolean lp = plugin.getIntegrationService() != null && plugin.getIntegrationService().isIntegrationHooked("luckperms");
        boolean vault = plugin.getIntegrationService() != null && plugin.getIntegrationService().isIntegrationHooked("vault");
        boolean maint = maintenanceService.isMaintenanceEnabled();

        CheapDiagnosticsSnapshot fresh = new CheapDiagnosticsSnapshot(
                now,
                tps1m,
                tps5m,
                tps15m,
                mspt,
                usedMem,
                totalMem,
                maxMem,
                cores,
                online,
                maxPlayers,
                enabledMods,
                totalMods,
                storageType,
                lp,
                vault,
                maint
        );

        cheapCache.set(fresh);
        return fresh;
    }

    public ExpensiveDiagnosticsSnapshot getExpensiveSnapshot(ServerUtilityConfig config, boolean forceRefresh) {
        long now = System.currentTimeMillis();
        long cacheTtl = (config != null ? config.expensiveDiagnosticsCacheSeconds() : 60) * 1000L;
        ExpensiveDiagnosticsSnapshot current = expensiveCache.get();

        if (!forceRefresh && current != null && (now - current.timestamp() < cacheTtl)) {
            return current;
        }

        int totalChunks = 0;
        int totalEntities = 0;
        Map<String, Integer> perWorldChunks = new HashMap<>();
        Map<String, Integer> perWorldEntities = new HashMap<>();

        try {
            for (World world : plugin.getServer().getWorlds()) {
                int chunks = world.getLoadedChunks().length;
                int entities = world.getEntityCount();

                totalChunks += chunks;
                totalEntities += entities;

                perWorldChunks.put(world.getName(), chunks);
                perWorldEntities.put(world.getName(), entities);
            }
        } catch (Throwable ignored) {}

        ExpensiveDiagnosticsSnapshot fresh = new ExpensiveDiagnosticsSnapshot(
                now,
                totalChunks,
                totalEntities,
                perWorldChunks,
                perWorldEntities
        );

        expensiveCache.set(fresh);
        return fresh;
    }
}
