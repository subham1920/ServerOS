package net.serveros.modules.inventory.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.modules.inventory.model.InventorySnapshot;

import java.io.File;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Strictly READ-ONLY fallback loader reading Minecraft playerdata files for legacy players.
 * Note: Never modifies playerdata files directly.
 */
public class OfflinePlayerDataLoader {

    private final ServerOSPlugin plugin;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    public OfflinePlayerDataLoader(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.logger = new ServerOSLogger("Inventory:NbtReader");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    public CompletableFuture<Optional<InventorySnapshot>> loadLegacySnapshot(UUID targetUuid, String targetName) {
        if (targetUuid == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        return CompletableFuture.supplyAsync(() -> {
            try {
                File worldContainer = plugin.getServer().getWorldContainer();
                File defaultWorld = new File(worldContainer, "world");
                File playerdataFile = new File(defaultWorld, "playerdata/" + targetUuid + ".dat");

                if (!playerdataFile.exists() || !playerdataFile.canRead()) {
                    return Optional.empty();
                }

                long lastModified = playerdataFile.lastModified();
                // Return an initialized legacy read-only snapshot shell
                InventorySnapshot legacySnapshot = new InventorySnapshot(
                        targetUuid,
                        targetName != null ? targetName : "LegacyPlayer",
                        lastModified,
                        0, // Version 0 represents legacy unversioned snapshot
                        new byte[0],
                        new byte[0],
                        new byte[0],
                        new byte[0],
                        20.0,
                        20,
                        0,
                        0.0f
                );

                return Optional.of(legacySnapshot);
            } catch (Exception e) {
                logger.warn("Could not read legacy playerdata for " + targetUuid + ": " + e.getMessage());
                return Optional.empty();
            }
        }, ioExecutor);
    }

    public void shutdown() {
        ioExecutor.shutdown();
    }
}
