package net.serveros.modules.inventory.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.inventory.model.InventorySnapshot;
import net.serveros.modules.inventory.model.InventoryType;
import net.serveros.modules.inventory.model.PendingInventoryUpdate;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Core service managing cached inventory snapshots, slot-level queued offline modifications,
 * and conflict validation on player join.
 */
public class InventoryService {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final SessionTokenService sessionTokenService;
    private final InventoryAuditService auditService;
    private final OfflinePlayerDataLoader legacyLoader;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    private final Map<UUID, InventorySnapshot> snapshotCache = new ConcurrentHashMap<>();
    private final Map<UUID, List<PendingInventoryUpdate>> pendingUpdatesCache = new ConcurrentHashMap<>();
    private final Map<UUID, CompletableFuture<Void>> mutationPipelines = new ConcurrentHashMap<>();

    public InventoryService(
            ServerOSPlugin plugin,
            SessionTokenService sessionTokenService,
            InventoryAuditService auditService,
            OfflinePlayerDataLoader legacyLoader
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.sessionTokenService = Objects.requireNonNull(sessionTokenService, "sessionTokenService cannot be null");
        this.auditService = Objects.requireNonNull(auditService, "auditService cannot be null");
        this.legacyLoader = Objects.requireNonNull(legacyLoader, "legacyLoader cannot be null");
        this.logger = new ServerOSLogger("Inventory:Service");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Loads a cached inventory snapshot for a player (from cache, storage, or legacy playerdata).
     */
    public CompletableFuture<Optional<InventorySnapshot>> loadSnapshot(UUID targetUuid, String targetName) {
        if (targetUuid == null) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        InventorySnapshot cached = snapshotCache.get(targetUuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(Optional.of(cached));
        }

        return storageService.loadData("inventories", targetUuid.toString()).thenComposeAsync(optData -> {
            if (optData.isPresent()) {
                InventorySnapshot snapshot = InventorySnapshot.deserialize(optData.get());
                if (snapshot != null) {
                    snapshotCache.put(targetUuid, snapshot);
                    return CompletableFuture.completedFuture(Optional.of(snapshot));
                }
            }
            // Fallback to legacy playerdata
            return legacyLoader.loadLegacySnapshot(targetUuid, targetName);
        }, ioExecutor);
    }

    /**
     * Captures a best-effort cached snapshot of an online player's inventory and persists it asynchronously.
     */
    public CompletableFuture<Void> captureAndSaveSnapshot(Player player) {
        if (player == null) {
            return CompletableFuture.completedFuture(null);
        }

        UUID uuid = player.getUniqueId();
        int version = sessionTokenService.getSessionVersion(uuid);
        InventorySnapshot snapshot = InventorySnapshot.fromPlayer(player, version);
        snapshotCache.put(uuid, snapshot);

        return storageService.saveData("inventories", uuid.toString(), snapshot.serialize());
    }

    /**
     * Queues a slot-level offline modification to be validated and applied on the player's next join.
     */
    public CompletableFuture<Void> queueOfflineUpdate(PendingInventoryUpdate update) {
        Objects.requireNonNull(update, "update cannot be null");
        UUID targetUuid = update.targetUuid();

        CompletableFuture<Void> resultFuture = new CompletableFuture<>();

        mutationPipelines.compute(targetUuid, (uuid, prev) -> {
            CompletableFuture<Void> base = (prev == null) ? CompletableFuture.completedFuture(null) : prev;
            return base.thenComposeAsync(v -> loadPendingUpdates(targetUuid).thenComposeAsync(currentList -> {
                currentList.add(update);
                pendingUpdatesCache.put(targetUuid, currentList);

                Map<String, Object> serialized = serializePendingUpdates(currentList);
                return storageService.saveData("pending-inventory-updates", targetUuid.toString(), serialized)
                        .thenRun(() -> resultFuture.complete(null))
                        .exceptionally(ex -> {
                            logger.severe("Failed to persist pending offline update for " + targetUuid + ": " + ex.getMessage(), ex);
                            resultFuture.completeExceptionally(ex);
                            return null;
                        });
            }, ioExecutor), ioExecutor);
        });

        return resultFuture;
    }

    public CompletableFuture<List<PendingInventoryUpdate>> loadPendingUpdates(UUID targetUuid) {
        if (targetUuid == null) {
            return CompletableFuture.completedFuture(new ArrayList<>());
        }

        List<PendingInventoryUpdate> cached = pendingUpdatesCache.get(targetUuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(new ArrayList<>(cached));
        }

        return storageService.loadData("pending-inventory-updates", targetUuid.toString()).thenApplyAsync(optData -> {
            List<PendingInventoryUpdate> list = new ArrayList<>();
            if (optData.isPresent()) {
                Object raw = optData.get().get("pending-updates");
                if (raw instanceof Map<?, ?> map) {
                    for (Object val : map.values()) {
                        if (val instanceof Map<?, ?> itemMap) {
                            @SuppressWarnings("unchecked")
                            PendingInventoryUpdate update = PendingInventoryUpdate.deserialize((Map<String, Object>) itemMap);
                            if (update != null) {
                                list.add(update);
                            }
                        }
                    }
                }
            }
            pendingUpdatesCache.put(targetUuid, list);
            return new ArrayList<>(list);
        }, ioExecutor);
    }

    /**
     * Validates and applies queued slot-level offline modifications upon player join on the main thread.
     */
    public void processPendingUpdatesOnJoin(Player player) {
        if (player == null || !player.isOnline()) return;

        UUID targetUuid = player.getUniqueId();
        loadPendingUpdates(targetUuid).thenAccept(updates -> {
            if (updates.isEmpty()) return;

            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (!player.isOnline()) return;

                List<PendingInventoryUpdate> remaining = new ArrayList<>();

                for (PendingInventoryUpdate op : updates) {
                    ItemStack currentLive = getItemInSlot(player, op.inventoryType(), op.slot());
                    byte[] currentLiveBytes = (currentLive != null && !currentLive.getType().isAir()) ?
                            currentLive.serializeAsBytes() : new byte[0];

                    boolean matches = Arrays.equals(currentLiveBytes, op.expectedItemBytes());

                    if (matches) {
                        // Apply safe modification
                        ItemStack requested = (op.requestedItemBytes().length > 0) ?
                                ItemStack.deserializeBytes(op.requestedItemBytes()) : null;

                        setItemInSlot(player, op.inventoryType(), op.slot(), requested);

                        auditService.log(
                                op.actorUuid(),
                                op.actorName(),
                                targetUuid,
                                player.getName(),
                                op.inventoryType(),
                                op.slot(),
                                "OFFLINE_APPLIED",
                                currentLive,
                                requested,
                                "APPLIED"
                        );
                    } else {
                        // Conflict rejected: live player had newer modification
                        auditService.log(
                                op.actorUuid(),
                                op.actorName(),
                                targetUuid,
                                player.getName(),
                                op.inventoryType(),
                                op.slot(),
                                "CONFLICT_REJECTED",
                                currentLive,
                                null,
                                "REJECTED_CONFLICT"
                        );
                        logger.warn("Rejected conflicted offline inventory edit for " + player.getName() + " on slot " + op.slot());
                    }
                }

                // Clear resolved updates or persist remaining unapplied updates
                if (remaining.isEmpty()) {
                    pendingUpdatesCache.remove(targetUuid);
                    storageService.deleteData("pending-inventory-updates", targetUuid.toString());
                } else {
                    pendingUpdatesCache.put(targetUuid, remaining);
                    Map<String, Object> map = new HashMap<>();
                    List<Map<String, Object>> serialized = new ArrayList<>();
                    for (PendingInventoryUpdate u : remaining) {
                        serialized.add(u.serialize());
                    }
                    map.put("updates", serialized);
                    storageService.saveData("pending-inventory-updates", targetUuid.toString(), map);
                }
            });
        });
    }

    public ItemStack getItemInSlot(Player player, InventoryType type, int slot) {
        return switch (type) {
            case MAIN -> (slot >= 0 && slot < 36) ? player.getInventory().getItem(slot) : null;
            case ARMOR -> switch (slot) {
                case 0 -> player.getInventory().getHelmet();
                case 1 -> player.getInventory().getChestplate();
                case 2 -> player.getInventory().getLeggings();
                case 3 -> player.getInventory().getBoots();
                default -> null;
            };
            case OFFHAND -> player.getInventory().getItemInOffHand();
            case ENDER_CHEST -> (slot >= 0 && slot < 27) ? player.getEnderChest().getItem(slot) : null;
        };
    }

    public void setItemInSlot(Player player, InventoryType type, int slot, ItemStack item) {
        switch (type) {
            case MAIN -> {
                if (slot >= 0 && slot < 36) player.getInventory().setItem(slot, item);
            }
            case ARMOR -> {
                switch (slot) {
                    case 0 -> player.getInventory().setHelmet(item);
                    case 1 -> player.getInventory().setChestplate(item);
                    case 2 -> player.getInventory().setLeggings(item);
                    case 3 -> player.getInventory().setBoots(item);
                }
            }
            case OFFHAND -> player.getInventory().setItemInOffHand(item);
            case ENDER_CHEST -> {
                if (slot >= 0 && slot < 27) player.getEnderChest().setItem(slot, item);
            }
        }
    }

    private Map<String, Object> serializePendingUpdates(List<PendingInventoryUpdate> list) {
        Map<String, Object> root = new HashMap<>();
        Map<String, Object> map = new HashMap<>();
        for (PendingInventoryUpdate u : list) {
            map.put(u.operationId().toString(), u.serialize());
        }
        root.put("pending-updates", map);
        return root;
    }

    public void shutdown() {
        snapshotCache.clear();
        pendingUpdatesCache.clear();
        mutationPipelines.clear();
        legacyLoader.shutdown();
        ioExecutor.shutdown();
    }
}
