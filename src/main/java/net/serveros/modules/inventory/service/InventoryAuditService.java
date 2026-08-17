package net.serveros.modules.inventory.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.inventory.model.InventoryAuditRecord;
import net.serveros.modules.inventory.model.InventoryType;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service managing persistent audit records for administrative inventory inspections and mutations.
 */
public class InventoryAuditService {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    private final Map<UUID, List<InventoryAuditRecord>> auditCache = new ConcurrentHashMap<>();

    public InventoryAuditService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.logger = new ServerOSLogger("Inventory:Audit");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    public void log(
            UUID actorUuid,
            String actorName,
            UUID targetUuid,
            String targetName,
            InventoryType type,
            int slot,
            String action,
            ItemStack oldItem,
            ItemStack newItem,
            String status
    ) {
        String oldSummary = summarizeItem(oldItem);
        String newSummary = summarizeItem(newItem);

        InventoryAuditRecord record = InventoryAuditRecord.create(
                actorUuid,
                actorName,
                targetUuid,
                targetName,
                type,
                slot,
                action,
                oldSummary,
                newSummary,
                status
        );

        auditCache.compute(targetUuid, (uuid, list) -> {
            List<InventoryAuditRecord> records = (list != null) ? list : new ArrayList<>();
            records.add(0, record);
            // Cap in-memory records to 100 per player
            if (records.size() > 100) {
                records = new ArrayList<>(records.subList(0, 100));
            }
            return records;
        });

        // Persist asynchronously
        ioExecutor.submit(() -> {
            loadAuditHistory(targetUuid).thenAccept(records -> {
                records.add(0, record);
                Map<String, Object> serialized = serializeAuditRecords(records);
                storageService.saveData("inventory-audit", targetUuid.toString(), serialized)
                        .exceptionally(ex -> {
                            logger.severe("Failed to persist inventory audit record for " + targetUuid + ": " + ex.getMessage(), ex);
                            return null;
                        });
            });
        });
    }

    public CompletableFuture<List<InventoryAuditRecord>> loadAuditHistory(UUID targetUuid) {
        if (targetUuid == null) {
            return CompletableFuture.completedFuture(new ArrayList<>());
        }

        List<InventoryAuditRecord> cached = auditCache.get(targetUuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(new ArrayList<>(cached));
        }

        return storageService.loadData("inventory-audit", targetUuid.toString()).thenApplyAsync(optData -> {
            List<InventoryAuditRecord> list = new ArrayList<>();
            if (optData.isPresent()) {
                Object raw = optData.get().get("audit-records");
                if (raw instanceof Map<?, ?> map) {
                    for (Object val : map.values()) {
                        if (val instanceof Map<?, ?> itemMap) {
                            @SuppressWarnings("unchecked")
                            InventoryAuditRecord record = InventoryAuditRecord.deserialize((Map<String, Object>) itemMap);
                            if (record != null) {
                                list.add(record);
                            }
                        }
                    }
                }
            }

            list.sort(Comparator.comparingLong(InventoryAuditRecord::timestamp).reversed());
            auditCache.put(targetUuid, list);
            return new ArrayList<>(list);
        }, ioExecutor);
    }

    public String summarizeItem(ItemStack item) {
        if (item == null) {
            return "AIR";
        }
        try {
            if (item.getType().isAir()) {
                return "AIR";
            }
        } catch (Throwable ignored) {
            if (item.getType() == Material.AIR) return "AIR";
        }

        StringBuilder sb = new StringBuilder();
        try {
            sb.append(item.getType().name()).append(" x").append(item.getAmount());
            if (item.hasItemMeta()) {
                var meta = item.getItemMeta();
                if (meta != null) {
                    if (meta.hasDisplayName()) {
                        sb.append(" (CustomName)");
                    }
                    if (meta.hasEnchants()) {
                        sb.append(" (Enchanted)");
                    }
                }
            }
        } catch (Throwable ignored) {
            return "ITEM";
        }
        return sb.toString();
    }

    private Map<String, Object> serializeAuditRecords(List<InventoryAuditRecord> list) {
        Map<String, Object> root = new HashMap<>();
        Map<String, Object> map = new HashMap<>();
        for (InventoryAuditRecord r : list) {
            map.put(r.auditId().toString(), r.serialize());
        }
        root.put("audit-records", map);
        return root;
    }

    public void shutdown() {
        auditCache.clear();
        ioExecutor.shutdown();
    }
}
