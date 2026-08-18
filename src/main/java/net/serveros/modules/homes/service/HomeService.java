package net.serveros.modules.homes.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageService;
import net.serveros.core.util.ValidationUtils;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeResult;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service managing home storage, caching, per-player ordered asynchronous mutations, and permission limits.
 */
public class HomeService {

    private static final int[] STANDARD_LIMITS = {1, 2, 3, 5, 10, 15, 20, 25, 30, 50, 75, 100};

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    private final Map<UUID, Map<String, Home>> cache = new ConcurrentHashMap<>();
    private final Map<UUID, CompletableFuture<Void>> mutationPipelines = new ConcurrentHashMap<>();

    public HomeService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.logger = new ServerOSLogger("Homes:Service");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Gets the configured maximum name length for homes.
     *
     * @return Max character length
     */
    public int getMaxNameLength() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("homes");
        return config != null ? config.getInt("homes.max-name-length", 32) : 32;
    }

    /**
     * Gets the default home limit when no permission is explicitly set.
     *
     * @return Default limit count
     */
    public int getDefaultLimit() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("homes");
        return config != null ? config.getInt("homes.default-limit", 5) : 5;
    }

    /**
     * Resolves the maximum number of homes permitted for a player based on permissions and configuration.
     *
     * @param player Target player
     * @return Effective home limit (or Integer.MAX_VALUE for unlimited)
     */
    public int getMaxHomes(Player player) {
        if (player == null) {
            return getDefaultLimit();
        }

        if (plugin.getPermissionService().hasPermission(player, "serveros.homes.unlimited") || player.isOp()) {
            return Integer.MAX_VALUE;
        }

        int max = getDefaultLimit();

        for (int limit : STANDARD_LIMITS) {
            if (plugin.getPermissionService().hasPermission(player, "serveros.homes.limit." + limit)) {
                if (limit > max) {
                    max = limit;
                }
            }
        }

        return max;
    }

    /**
     * Gets a defensive, unmodifiable snapshot of currently cached homes for a player.
     *
     * @param playerUuid Player UUID
     * @return Unmodifiable map of homes or empty map if not cached
     */
    public Map<String, Home> getCachedHomes(UUID playerUuid) {
        if (playerUuid == null) {
            return Collections.emptyMap();
        }
        Map<String, Home> cached = cache.get(playerUuid);
        if (cached == null) {
            return Collections.emptyMap();
        }
        return Collections.unmodifiableMap(new HashMap<>(cached));
    }

    /**
     * Loads or retrieves all homes belonging to a player.
     *
     * @param playerUuid Player UUID
     * @return Future containing map of homes keyed by normalized lowercase name
     */
    public CompletableFuture<Map<String, Home>> getHomes(UUID playerUuid) {
        if (playerUuid == null) {
            return CompletableFuture.completedFuture(Collections.emptyMap());
        }

        Map<String, Home> cached = cache.get(playerUuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(new HashMap<>(cached));
        }

        return storageService.loadData("homes", playerUuid.toString()).thenApplyAsync(optionalData -> {
            Map<String, Home> homesMap = new ConcurrentHashMap<>();
            if (optionalData.isPresent()) {
                Map<String, Object> data = optionalData.get();
                Object rawHomes = data.get("homes");
                if (rawHomes instanceof Map<?, ?> rawMap) {
                    for (Map.Entry<?, ?> entry : rawMap.entrySet()) {
                        if (entry.getValue() instanceof Map<?, ?> homeData) {
                            @SuppressWarnings("unchecked")
                            Home home = Home.deserialize(playerUuid, (Map<String, Object>) homeData);
                            if (home != null) {
                                homesMap.put(home.getNormalizedName(), home);
                            }
                        }
                    }
                }
            }
            cache.put(playerUuid, homesMap);
            return new HashMap<>(homesMap);
        }, ioExecutor);
    }

    /**
     * Gets a single home by name.
     *
     * @param playerUuid Player UUID
     * @param name       Home name
     * @return Future containing Optional Home
     */
    public CompletableFuture<Optional<Home>> getHome(UUID playerUuid, String name) {
        if (name == null || name.isBlank()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        String normalized = name.trim().toLowerCase(Locale.ROOT);
        return getHomes(playerUuid).thenApply(homes -> Optional.ofNullable(homes.get(normalized)));
    }

    /**
     * Validates a candidate home name.
     *
     * @param name Name string
     * @return HomeResult indicating validity (SUCCESS, INVALID_NAME, NAME_TOO_LONG)
     */
    public HomeResult validateHomeName(String name) {
        if (name == null || name.trim().isEmpty()) {
            return HomeResult.INVALID_NAME;
        }
        String trimmed = name.trim();
        if (trimmed.length() > getMaxNameLength()) {
            return HomeResult.NAME_TOO_LONG;
        }
        if (trimmed.contains("..") || trimmed.contains("/") || trimmed.contains("\\") || trimmed.contains("\0")) {
            return HomeResult.INVALID_NAME;
        }
        return HomeResult.SUCCESS;
    }

    /**
     * Creates a new home for a player with ordered asynchronous persistence.
     *
     * @param player   Player creating home
     * @param name     Home name
     * @param location Home location
     * @return Future returning HomeResult outcome
     */
    public CompletableFuture<HomeResult> setHome(Player player, String name, Location location) {
        Objects.requireNonNull(player, "player cannot be null");
        Objects.requireNonNull(location, "location cannot be null");

        HomeResult nameCheck = validateHomeName(name);
        if (!nameCheck.isSuccess()) {
            return CompletableFuture.completedFuture(nameCheck);
        }

        if (location.getWorld() == null || !ValidationUtils.isValidCoordinates(location.getX(), location.getY(), location.getZ())) {
            return CompletableFuture.completedFuture(HomeResult.INVALID_LOCATION);
        }

        UUID playerUuid = player.getUniqueId();
        int maxHomes = getMaxHomes(player);

        CompletableFuture<HomeResult> resultFuture = new CompletableFuture<>();
        mutationPipelines.compute(playerUuid, (uuid, prevFuture) -> {
            CompletableFuture<Void> base = (prevFuture == null) ? CompletableFuture.completedFuture(null) : prevFuture;
            return base.thenComposeAsync(v -> getHomes(playerUuid).thenComposeAsync(currentHomes -> {
                String normalized = name.trim().toLowerCase(Locale.ROOT);

                // Duplicate name check
                if (currentHomes.containsKey(normalized)) {
                    resultFuture.complete(HomeResult.DUPLICATE_NAME);
                    return CompletableFuture.completedFuture(null);
                }

                // Home limit check
                if (currentHomes.size() >= maxHomes) {
                    resultFuture.complete(HomeResult.LIMIT_REACHED);
                    return CompletableFuture.completedFuture(null);
                }

                Home newHome = Home.fromLocation(playerUuid, name, location);
                Map<String, Home> playerCache = cache.computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>());
                playerCache.put(newHome.getNormalizedName(), newHome);

                Map<String, Object> serialized = serializeHomes(playerCache);
                return storageService.saveData("homes", playerUuid.toString(), serialized)
                        .thenRun(() -> resultFuture.complete(HomeResult.SUCCESS))
                        .exceptionally(ex -> {
                            logger.severe("Failed to save home for player " + playerUuid + ": " + ex.getMessage(), ex);
                            resultFuture.complete(HomeResult.STORAGE_ERROR);
                            return null;
                        });
            }, ioExecutor), ioExecutor);
        });

        return resultFuture;
    }

    /**
     * Admin set-home for an arbitrary target player.
     *
     * @param targetUuid Target player UUID
     * @param name       Home name
     * @param location   Home location
     * @return Future returning HomeResult outcome
     */
    public CompletableFuture<HomeResult> setHomeAdmin(UUID targetUuid, String name, Location location) {
        Objects.requireNonNull(targetUuid, "targetUuid cannot be null");
        Objects.requireNonNull(location, "location cannot be null");

        HomeResult nameCheck = validateHomeName(name);
        if (!nameCheck.isSuccess()) {
            return CompletableFuture.completedFuture(nameCheck);
        }

        if (location.getWorld() == null || !ValidationUtils.isValidCoordinates(location.getX(), location.getY(), location.getZ())) {
            return CompletableFuture.completedFuture(HomeResult.INVALID_LOCATION);
        }

        CompletableFuture<HomeResult> resultFuture = new CompletableFuture<>();
        mutationPipelines.compute(targetUuid, (uuid, prevFuture) -> {
            CompletableFuture<Void> base = (prevFuture == null) ? CompletableFuture.completedFuture(null) : prevFuture;
            return base.thenComposeAsync(v -> getHomes(targetUuid).thenComposeAsync(currentHomes -> {
                Home newHome = Home.fromLocation(targetUuid, name, location);
                Map<String, Home> playerCache = cache.computeIfAbsent(targetUuid, k -> new ConcurrentHashMap<>());
                playerCache.put(newHome.getNormalizedName(), newHome);

                Map<String, Object> serialized = serializeHomes(playerCache);
                return storageService.saveData("homes", targetUuid.toString(), serialized)
                        .thenRun(() -> resultFuture.complete(HomeResult.SUCCESS))
                        .exceptionally(ex -> {
                            logger.severe("Failed to admin save home for player " + targetUuid + ": " + ex.getMessage(), ex);
                            resultFuture.complete(HomeResult.STORAGE_ERROR);
                            return null;
                        });
            }, ioExecutor), ioExecutor);
        });

        return resultFuture;
    }

    /**
     * Deletes a home by name with ordered asynchronous persistence.
     *
     * @param playerUuid Player UUID
     * @param name       Home name
     * @return Future returning HomeResult outcome
     */
    public CompletableFuture<HomeResult> deleteHome(UUID playerUuid, String name) {
        if (playerUuid == null || name == null || name.isBlank()) {
            return CompletableFuture.completedFuture(HomeResult.INVALID_NAME);
        }

        String normalized = name.trim().toLowerCase(Locale.ROOT);

        CompletableFuture<HomeResult> resultFuture = new CompletableFuture<>();
        mutationPipelines.compute(playerUuid, (uuid, prevFuture) -> {
            CompletableFuture<Void> base = (prevFuture == null) ? CompletableFuture.completedFuture(null) : prevFuture;
            return base.thenComposeAsync(v -> getHomes(playerUuid).thenComposeAsync(currentHomes -> {
                if (!currentHomes.containsKey(normalized)) {
                    resultFuture.complete(HomeResult.NOT_FOUND);
                    return CompletableFuture.completedFuture(null);
                }

                Map<String, Home> playerCache = cache.computeIfAbsent(playerUuid, k -> new ConcurrentHashMap<>());
                playerCache.remove(normalized);

                if (playerCache.isEmpty()) {
                    return storageService.deleteData("homes", playerUuid.toString())
                            .thenRun(() -> resultFuture.complete(HomeResult.SUCCESS))
                            .exceptionally(ex -> {
                                logger.severe("Failed to delete home data file for " + playerUuid + ": " + ex.getMessage(), ex);
                                resultFuture.complete(HomeResult.STORAGE_ERROR);
                                return null;
                            });
                } else {
                    Map<String, Object> serialized = serializeHomes(playerCache);
                    return storageService.saveData("homes", playerUuid.toString(), serialized)
                            .thenRun(() -> resultFuture.complete(HomeResult.SUCCESS))
                            .exceptionally(ex -> {
                                logger.severe("Failed to update homes after delete for " + playerUuid + ": " + ex.getMessage(), ex);
                                resultFuture.complete(HomeResult.STORAGE_ERROR);
                                return null;
                            });
                }
            }, ioExecutor), ioExecutor);
        });

        return resultFuture;
    }

    private Map<String, Object> serializeHomes(Map<String, Home> homesMap) {
        Map<String, Object> root = new HashMap<>();
        Map<String, Object> serializedHomes = new HashMap<>();
        for (Home home : homesMap.values()) {
            serializedHomes.put(home.getNormalizedName(), home.serialize());
        }
        root.put("homes", serializedHomes);
        return root;
    }

    public void invalidateCache(UUID playerUuid) {
        if (playerUuid != null) {
            cache.remove(playerUuid);
        }
    }

    public void clearCache() {
        cache.clear();
    }

    public void shutdown() {
        clearCache();
        mutationPipelines.clear();
        ioExecutor.shutdown();
    }
}
