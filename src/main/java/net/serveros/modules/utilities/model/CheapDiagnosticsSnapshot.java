package net.serveros.modules.utilities.model;

/**
 * Immutable snapshot of frequently sampled lightweight server metrics.
 */
public record CheapDiagnosticsSnapshot(
        long timestamp,
        double tps1m,
        double tps5m,
        double tps15m,
        double mspt,
        long usedMemoryMb,
        long totalMemoryMb,
        long maxMemoryMb,
        int cpuCores,
        int onlinePlayers,
        int maxPlayers,
        int enabledModules,
        int totalModules,
        String storageBackend,
        boolean luckPermsHooked,
        boolean vaultHooked,
        boolean maintenanceActive
) {
}
