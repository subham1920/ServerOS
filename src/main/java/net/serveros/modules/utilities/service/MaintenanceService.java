package net.serveros.modules.utilities.service;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.utilities.model.MaintenanceState;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Service managing persistent server maintenance mode and authorization bypasses.
 */
public class MaintenanceService {

    private static final String STORAGE_CATEGORY = "utilities";
    private static final String STORAGE_KEY = "maintenance";

    private final ServerOSPlugin plugin;
    private final UtilityAuthorizationService authService;
    private final AtomicReference<MaintenanceState> state = new AtomicReference<>(MaintenanceState.disabled());

    public MaintenanceService(ServerOSPlugin plugin, UtilityAuthorizationService authService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.authService = Objects.requireNonNull(authService, "authService cannot be null");
    }

    public CompletableFuture<Void> loadState() {
        if (plugin.getStorageService() == null) {
            return CompletableFuture.completedFuture(null);
        }

        return plugin.getStorageService().loadData(STORAGE_CATEGORY, STORAGE_KEY).thenAccept(optMap -> {
            if (optMap.isPresent()) {
                MaintenanceState loaded = MaintenanceState.deserialize(optMap.get());
                state.set(loaded);
            }
        }).exceptionally(ex -> {
            plugin.getLogger().warning("Failed to load maintenance state from storage: " + ex.getMessage());
            return null;
        });
    }

    public CompletableFuture<Void> setMaintenance(boolean enabled, String reason, CommandSender sender) {
        UUID actorUuid = (sender instanceof Player p) ? p.getUniqueId() : null;
        String actorName = (sender != null) ? sender.getName() : "Console";
        MaintenanceState updated = MaintenanceState.of(enabled, reason, actorUuid, actorName);

        state.set(updated);

        if (plugin.getStorageService() != null) {
            return plugin.getStorageService().saveData(STORAGE_CATEGORY, STORAGE_KEY, updated.serialize());
        }
        return CompletableFuture.completedFuture(null);
    }

    public MaintenanceState getState() {
        return state.get();
    }

    public boolean isMaintenanceEnabled() {
        return state.get().enabled();
    }

    public boolean canBypassMaintenance(UUID playerUuid) {
        if (playerUuid == null) return false;
        return authService.hasPermission(playerUuid, "serveros.utilities.maintenance.bypass");
    }
}
