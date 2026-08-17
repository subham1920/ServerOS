package net.serveros.modules.staff.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.staff.model.StaffSession;

import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service managing durable persistence of StaffSession recovery records to guarantee crash and disconnect safety.
 */
public class StaffRecoveryService {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final ExecutorService ioExecutor = Executors.newVirtualThreadPerTaskExecutor();

    public StaffRecoveryService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
    }

    public CompletableFuture<Void> persistSession(StaffSession session) {
        if (session == null) return CompletableFuture.completedFuture(null);
        return storageService.saveData("staff-sessions", session.playerUuid().toString(), session.serialize());
    }

    public CompletableFuture<Optional<StaffSession>> loadSession(UUID staffUuid) {
        if (staffUuid == null) return CompletableFuture.completedFuture(Optional.empty());

        return storageService.loadData("staff-sessions", staffUuid.toString()).thenApplyAsync(optData -> {
            if (optData.isPresent()) {
                StaffSession session = StaffSession.deserialize(optData.get());
                return Optional.ofNullable(session);
            }
            return Optional.empty();
        }, ioExecutor);
    }

    public CompletableFuture<Boolean> deleteSession(UUID staffUuid) {
        if (staffUuid == null) return CompletableFuture.completedFuture(false);
        return storageService.deleteData("staff-sessions", staffUuid.toString());
    }

    public CompletableFuture<Boolean> hasPendingSession(UUID staffUuid) {
        if (staffUuid == null) return CompletableFuture.completedFuture(false);
        return loadSession(staffUuid).thenApply(Optional::isPresent);
    }

    public void shutdown() {
        ioExecutor.shutdown();
    }
}
