package net.serveros.modules.warps.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageService;
import net.serveros.core.util.ValidationUtils;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpAccessType;
import net.serveros.modules.warps.model.WarpResult;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/**
 * Service managing warp persistence, in-memory caching, sequential asynchronous mutations,
 * access evaluation, and permission limits.
 */
public class WarpService {

    private static final int[] STANDARD_LIMITS = {1, 2, 3, 5, 10, 15, 20, 25, 30, 50, 75, 100};

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    private final Map<String, Warp> cache = new ConcurrentHashMap<>();
    private CompletableFuture<Void> mutationPipeline = CompletableFuture.completedFuture(null);

    public WarpService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.logger = new ServerOSLogger("Warps:Service");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Initializes the warp cache by loading all warps asynchronously from storage.
     */
    public CompletableFuture<Void> init() {
        return storageService.listKeys("warps").thenComposeAsync(keys -> {
            if (keys.isEmpty()) {
                logger.debug("No stored warps found.");
                return CompletableFuture.completedFuture(null);
            }

            List<CompletableFuture<Void>> futures = new ArrayList<>();
            for (String key : keys) {
                futures.add(storageService.loadData("warps", key).thenAccept(optData -> {
                    if (optData.isPresent()) {
                        Warp warp = Warp.deserialize(optData.get());
                        if (warp != null) {
                            cache.put(warp.getNormalizedName(), warp);
                        }
                    }
                }));
            }

            @SuppressWarnings("unchecked")
            CompletableFuture<Void>[] array = futures.toArray(new CompletableFuture[0]);
            return CompletableFuture.allOf(array)
                    .thenRun(() -> logger.info("Loaded " + cache.size() + " warps into memory."));
        }, ioExecutor);
    }

    public int getMaxNameLength() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("warps");
        return config != null ? config.getInt("warps.max-name-length", 32) : 32;
    }

    public int getDefaultLimit() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("warps");
        return config != null ? config.getInt("warps.default-limit", 10) : 10;
    }

    public int getMaxWarps(Player player) {
        if (player == null) {
            return getDefaultLimit();
        }

        if (plugin.getPermissionService().hasPermission(player, "serveros.warps.unlimited") || player.isOp()) {
            return Integer.MAX_VALUE;
        }

        int max = getDefaultLimit();
        for (int limit : STANDARD_LIMITS) {
            if (plugin.getPermissionService().hasPermission(player, "serveros.warps.limit." + limit)) {
                if (limit > max) {
                    max = limit;
                }
            }
        }
        return max;
    }

    public boolean hasAccess(Player player, Warp warp) {
        if (player == null || warp == null) return false;
        if (plugin.getPermissionService().hasPermission(player, "serveros.warps.admin") || player.isOp()) {
            return true;
        }

        if (warp.accessType() == WarpAccessType.ADMIN_ONLY) {
            return false;
        }

        if (warp.accessType() == WarpAccessType.PERMISSION_RESTRICTED) {
            String perm = warp.customPermission();
            if (perm == null || perm.isBlank()) {
                perm = "serveros.warps.warp." + warp.getNormalizedName();
            }
            return plugin.getPermissionService().hasPermission(player, perm);
        }

        return plugin.getPermissionService().hasPermission(player, "serveros.warps.use");
    }

    public Collection<Warp> getAllWarps() {
        return Collections.unmodifiableCollection(cache.values());
    }

    public List<Warp> getAccessibleWarps(Player player) {
        List<Warp> list = new ArrayList<>();
        for (Warp warp : cache.values()) {
            if (hasAccess(player, warp)) {
                list.add(warp);
            }
        }
        list.sort(Comparator.comparing(Warp::name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public Optional<Warp> getWarp(String name) {
        if (name == null || name.isBlank()) return Optional.empty();
        return Optional.ofNullable(cache.get(name.trim().toLowerCase(Locale.ROOT)));
    }

    /**
     * Validates a candidate warp name.
     */
    public WarpResult validateWarpName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return WarpResult.INVALID_NAME;
        }
        String trimmed = name.trim();
        if (trimmed.length() > getMaxNameLength()) {
            return WarpResult.NAME_TOO_LONG;
        }
        if (trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\") || trimmed.contains("\0")) {
            return WarpResult.INVALID_NAME;
        }
        return WarpResult.SUCCESS;
    }

    public CompletableFuture<WarpResult> createWarp(
            Player creator,
            String name,
            String description,
            Material icon,
            Location location,
            WarpAccessType accessType,
            String customPermission
    ) {
        WarpResult nameCheck = validateWarpName(name);
        if (!nameCheck.isSuccess()) {
            return CompletableFuture.completedFuture(nameCheck);
        }

        String trimmedName = name.trim();
        String normalized = trimmedName.toLowerCase(Locale.ROOT);

        if (location == null || location.getWorld() == null) {
            return CompletableFuture.completedFuture(WarpResult.UNSAFE_DESTINATION);
        }

        if (cache.containsKey(normalized)) {
            return CompletableFuture.completedFuture(WarpResult.DUPLICATE_NAME);
        }

        // Check creator limits
        if (creator != null) {
            int limit = getMaxWarps(creator);
            long currentCreatedCount = cache.values().stream()
                    .filter(w -> w.creatorUuid().equals(creator.getUniqueId()))
                    .count();
            if (currentCreatedCount >= limit) {
                return CompletableFuture.completedFuture(WarpResult.LIMIT_REACHED);
            }
        }

        UUID creatorUuid = creator != null ? creator.getUniqueId() : new UUID(0L, 0L);
        String creatorName = creator != null ? creator.getName() : "Console";

        Warp warp = Warp.create(creatorUuid, creatorName, trimmedName, description, icon, location, accessType, customPermission);
        cache.put(normalized, warp);

        return queueMutation(() -> storageService.saveData("warps", normalized, warp.serialize())
                .thenApply(v -> WarpResult.SUCCESS)
                .exceptionally(ex -> {
                    logger.severe("Failed to persist warp " + normalized + ": " + ex.getMessage(), ex);
                    return WarpResult.STORAGE_ERROR;
                }));
    }

    public CompletableFuture<WarpResult> updateWarp(Warp updatedWarp) {
        Objects.requireNonNull(updatedWarp, "updatedWarp cannot be null");
        String normalized = updatedWarp.getNormalizedName();

        cache.put(normalized, updatedWarp);

        return queueMutation(() -> storageService.saveData("warps", normalized, updatedWarp.serialize())
                .thenApply(v -> WarpResult.SUCCESS)
                .exceptionally(ex -> {
                    logger.severe("Failed to update warp " + normalized + ": " + ex.getMessage(), ex);
                    return WarpResult.STORAGE_ERROR;
                }));
    }

    public CompletableFuture<WarpResult> deleteWarp(String name) {
        if (name == null || name.isBlank()) {
            return CompletableFuture.completedFuture(WarpResult.NOT_FOUND);
        }

        String normalized = name.trim().toLowerCase(Locale.ROOT);
        Warp removed = cache.remove(normalized);
        if (removed == null) {
            return CompletableFuture.completedFuture(WarpResult.NOT_FOUND);
        }

        return queueMutation(() -> storageService.deleteData("warps", normalized)
                .thenApply(v -> WarpResult.SUCCESS)
                .exceptionally(ex -> {
                    logger.severe("Failed to delete warp " + normalized + ": " + ex.getMessage(), ex);
                    return WarpResult.STORAGE_ERROR;
                }));
    }

    private synchronized CompletableFuture<WarpResult> queueMutation(Supplier<CompletableFuture<WarpResult>> mutation) {
        CompletableFuture<WarpResult> resultFuture = new CompletableFuture<>();
        mutationPipeline = mutationPipeline.thenComposeAsync(v ->
                mutation.get().thenAccept(res -> resultFuture.complete(res))
                        .exceptionally(ex -> {
                            resultFuture.completeExceptionally(ex);
                            return null;
                        }), ioExecutor);
        return resultFuture;
    }

    public void shutdown() {
        cache.clear();
        ioExecutor.shutdown();
    }
}
