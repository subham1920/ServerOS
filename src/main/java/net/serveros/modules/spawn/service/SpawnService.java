package net.serveros.modules.spawn.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.location.TeleportSafetyStatus;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageService;
import net.serveros.core.util.ValidationUtils;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnResult;
import net.serveros.modules.spawn.model.SpawnRoutingMode;
import net.serveros.modules.spawn.model.SpawnType;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Core service managing ServerOS spawn points, discrete asynchronous persistence,
 * caching, and deterministic spawn hierarchy resolution.
 */
public class SpawnService {

    public static final String KEY_GLOBAL = "global";
    public static final String KEY_FIRST_JOIN = "first-join";
    public static final String PREFIX_WORLD = "world_";
    public static final String PREFIX_GROUP = "group_";

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final SpawnAuthorizationService authorizationService;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    private final Map<String, SpawnPoint> cache = new ConcurrentHashMap<>();
    private final Map<String, CompletableFuture<Void>> mutationPipelines = new ConcurrentHashMap<>();
    private volatile boolean initialized = false;

    public SpawnService(ServerOSPlugin plugin, SpawnAuthorizationService authorizationService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
        this.logger = new ServerOSLogger("Spawn:Service");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    private final CompletableFuture<Void> initFuture = new CompletableFuture<>();

    /**
     * Initializes the spawn cache by asynchronously loading all stored spawn records.
     */
    public CompletableFuture<Void> init() {
        return CompletableFuture.runAsync(() -> {
            try {
                List<String> keys = storageService.listKeys("spawns").join();
                for (String key : keys) {
                    try {
                        Optional<Map<String, Object>> data = storageService.loadData("spawns", key).join();
                        if (data.isPresent()) {
                            SpawnPoint point = SpawnPoint.deserialize(key, data.get());
                            if (point != null) {
                                cache.put(key, point);
                            }
                        }
                    } catch (Exception e) {
                        logger.warning("Failed to load spawn key: " + key + " - " + e.getMessage());
                    }
                }
                initialized = true;
                initFuture.complete(null);
                logger.info("Spawn service initialized with " + cache.size() + " active spawn points.");
            } catch (Exception ex) {
                logger.severe("Failed to initialize spawn storage: " + ex.getMessage(), ex);
                initialized = true;
                initFuture.complete(null);
            }
        }, ioExecutor);
    }

    public CompletableFuture<Void> getInitFuture() {
        return initFuture;
    }

    public void awaitReady() {
        awaitReady(2000);
    }

    public void awaitReady(long timeoutMillis) {
        if (initialized) return;
        try {
            initFuture.get(timeoutMillis, java.util.concurrent.TimeUnit.MILLISECONDS);
        } catch (Exception ignored) {}
    }

    public SpawnRoutingMode getRoutingMode() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        if (config == null) return SpawnRoutingMode.GLOBAL_FIRST;
        return SpawnRoutingMode.fromString(config.getString("spawn.world-selection.mode", "GLOBAL_FIRST"));
    }

    public boolean isFallbackToVanilla() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config == null || config.getBoolean("spawn.world-selection.fallback-to-vanilla", true);
    }

    public boolean isFirstJoinEnabled() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config == null || config.getBoolean("spawn.first-join.enabled", true);
    }

    public boolean isForceSpawnOnJoin() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null && config.getBoolean("spawn.join.force-spawn-on-join", false);
    }

    public boolean isForceServerSpawnOnRespawn() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null && config.getBoolean("spawn.respawn.force-server-spawn", false);
    }

    public boolean isOverrideBedSpawn() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null && config.getBoolean("spawn.respawn.override-bed-spawn", false);
    }

    public boolean isOverrideAnchorSpawn() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("spawn");
        return config != null && config.getBoolean("spawn.respawn.override-anchor-spawn", false);
    }

    // ==========================================
    // SPAWN POINT RETRIEVAL & LOOKUPS
    // ==========================================

    public Optional<SpawnPoint> getGlobalSpawn() {
        return Optional.ofNullable(cache.get(KEY_GLOBAL));
    }

    public Optional<SpawnPoint> getFirstJoinSpawn() {
        return Optional.ofNullable(cache.get(KEY_FIRST_JOIN));
    }

    public Optional<SpawnPoint> getWorldSpawn(UUID worldUuid) {
        if (worldUuid == null) return Optional.empty();
        return Optional.ofNullable(cache.get(PREFIX_WORLD + worldUuid));
    }

    public Optional<SpawnPoint> getGroupSpawn(String groupRankId) {
        if (groupRankId == null || groupRankId.isBlank()) return Optional.empty();
        return Optional.ofNullable(cache.get(PREFIX_GROUP + groupRankId.toLowerCase(Locale.ROOT)));
    }

    public Map<String, SpawnPoint> getAllSpawns() {
        return Collections.unmodifiableMap(new HashMap<>(cache));
    }

    public List<SpawnPoint> getAllGroupSpawns() {
        List<SpawnPoint> groups = new ArrayList<>();
        for (Map.Entry<String, SpawnPoint> entry : cache.entrySet()) {
            if (entry.getKey().startsWith(PREFIX_GROUP)) {
                groups.add(entry.getValue());
            }
        }
        groups.sort((a, b) -> Integer.compare(b.priority(), a.priority()));
        return groups;
    }

    public List<SpawnPoint> getAllWorldSpawns() {
        List<SpawnPoint> worlds = new ArrayList<>();
        for (Map.Entry<String, SpawnPoint> entry : cache.entrySet()) {
            if (entry.getKey().startsWith(PREFIX_WORLD)) {
                worlds.add(entry.getValue());
            }
        }
        return worlds;
    }

    // ==========================================
    // DETERMINISTIC SPAWN ROUTING RESOLUTION
    // ==========================================

    /**
     * Resolves the target {@link ResolvedSpawnTarget} for a player based on hierarchy configuration.
     *
     * @param player           Player requesting spawn
     * @param mode             Routing mode (GLOBAL_FIRST or WORLD_FIRST)
     * @param isJoinOrRespawn  If true, cascades automatically past unsafe/unavailable spawns to ensure a safe spawn
     * @return Resolved spawn destination and metadata
     */
    public ResolvedSpawnTarget resolveSpawn(Player player, SpawnRoutingMode mode, boolean isJoinOrRespawn) {
        Objects.requireNonNull(player, "player cannot be null");
        if (mode == null) mode = getRoutingMode();

        List<SpawnPointCandidate> candidates = buildCandidateList(player, mode);

        for (SpawnPointCandidate candidate : candidates) {
            Location loc = candidate.location();
            if (loc == null || loc.getWorld() == null) {
                if (!isJoinOrRespawn) {
                    return new ResolvedSpawnTarget(candidate.sourceType(), null, TeleportSafetyStatus.WORLD_UNAVAILABLE, candidate.point());
                }
                continue; // Cascade down for join/respawn
            }

            TeleportSafetyStatus safety = plugin.getLocationService().checkSafety(loc);
            if (safety.isSafe()) {
                return new ResolvedSpawnTarget(candidate.sourceType(), loc, safety, candidate.point());
            }

            if (!isJoinOrRespawn) {
                // Interactive command: return the exact safety error for the primary resolved spawn
                return new ResolvedSpawnTarget(candidate.sourceType(), loc, safety, candidate.point());
            }
            // For join/respawn, continue cascading to find a safe fallback
        }

        // Ultimate fallback: Native world spawn
        if (isFallbackToVanilla() && player.getWorld() != null) {
            Location vanilla = player.getWorld().getSpawnLocation();
            TeleportSafetyStatus safety = plugin.getLocationService().checkSafety(vanilla);
            return new ResolvedSpawnTarget(SpawnType.WORLD, vanilla, safety, null);
        }

        return new ResolvedSpawnTarget(SpawnType.GLOBAL, null, TeleportSafetyStatus.UNSAFE_LOCATION, null);
    }

    /**
     * Resolves the initial first-join destination for brand-new connecting players.
     */
    public Location resolveFirstJoinLocation(World defaultWorld) {
        Optional<SpawnPoint> optFirstJoin = getFirstJoinSpawn();
        if (optFirstJoin.isPresent()) {
            Location loc = optFirstJoin.get().toLocation(plugin.getServer());
            if (loc != null && plugin.getLocationService().isSafeLocation(loc)) {
                return loc;
            }
        }

        Optional<SpawnPoint> optGlobal = getGlobalSpawn();
        if (optGlobal.isPresent()) {
            Location loc = optGlobal.get().toLocation(plugin.getServer());
            if (loc != null && plugin.getLocationService().isSafeLocation(loc)) {
                return loc;
            }
        }

        if (defaultWorld != null) {
            Optional<SpawnPoint> optWorld = getWorldSpawn(defaultWorld.getUID());
            if (optWorld.isPresent()) {
                Location loc = optWorld.get().toLocation(plugin.getServer());
                if (loc != null && plugin.getLocationService().isSafeLocation(loc)) {
                    return loc;
                }
            }
            return defaultWorld.getSpawnLocation();
        }

        return null;
    }

    private List<SpawnPointCandidate> buildCandidateList(Player player, SpawnRoutingMode mode) {
        List<SpawnPointCandidate> list = new ArrayList<>();

        // 1. Group / Rank Spawns (Matching effective rank from Phase 7 RankService)
        String effectiveRankId = resolvePlayerRankId(player);
        if (effectiveRankId != null && !effectiveRankId.isBlank()) {
            Optional<SpawnPoint> groupSpawn = getGroupSpawn(effectiveRankId);
            groupSpawn.ifPresent(point -> list.add(new SpawnPointCandidate(
                    SpawnType.GROUP,
                    point.toLocation(plugin.getServer()),
                    point
            )));
        }

        // 2. Mode-Based Hierarchy
        World currentWorld = player.getWorld();
        Optional<SpawnPoint> worldSpawn = currentWorld != null ? getWorldSpawn(currentWorld.getUID()) : Optional.empty();
        Optional<SpawnPoint> globalSpawn = getGlobalSpawn();

        if (mode == SpawnRoutingMode.WORLD_FIRST) {
            worldSpawn.ifPresent(point -> list.add(new SpawnPointCandidate(SpawnType.WORLD, point.toLocation(plugin.getServer()), point)));
            globalSpawn.ifPresent(point -> list.add(new SpawnPointCandidate(SpawnType.GLOBAL, point.toLocation(plugin.getServer()), point)));
        } else {
            globalSpawn.ifPresent(point -> list.add(new SpawnPointCandidate(SpawnType.GLOBAL, point.toLocation(plugin.getServer()), point)));
            worldSpawn.ifPresent(point -> list.add(new SpawnPointCandidate(SpawnType.WORLD, point.toLocation(plugin.getServer()), point)));
        }

        return list;
    }

    private String resolvePlayerRankId(Player player) {
        if (player == null) return null;
        if (plugin.getModuleManager() != null) {
            var optRanks = plugin.getModuleManager().getModule("ranks");
            if (optRanks.isPresent() && optRanks.get() instanceof RanksModule rankMod) {
                try {
                    EffectiveRank eff = rankMod.getRankService().getCachedPlayerEffectiveRank(player.getUniqueId());
                    if (eff != null && eff.primaryGroupId() != null && !eff.primaryGroupId().equals("default")) {
                        return eff.primaryGroupId();
                    }
                    CompletableFuture<EffectiveRank> future = rankMod.getRankService().getPlayerEffectiveRank(player.getUniqueId());
                    if (future != null && future.isDone() && !future.isCompletedExceptionally()) {
                        EffectiveRank fRank = future.getNow(null);
                        if (fRank != null && fRank.primaryGroupId() != null) {
                            return fRank.primaryGroupId();
                        }
                    }
                    if (eff != null && eff.primaryGroupId() != null) {
                        return eff.primaryGroupId();
                    }
                } catch (Exception ignored) {}
            }
        }
        return plugin.getPermissionService().getPrimaryGroup(player);
    }

    private record SpawnPointCandidate(SpawnType sourceType, Location location, SpawnPoint point) {}

    public record ResolvedSpawnTarget(
            SpawnType type,
            Location location,
            TeleportSafetyStatus safetyStatus,
            SpawnPoint spawnPoint
    ) {
        public boolean isTeleportable() {
            return location != null && safetyStatus.isSafe();
        }
    }

    // ==========================================
    // MUTATION METHODS (ORDERED ASYNC PIPELINE)
    // ==========================================

    public CompletableFuture<SpawnResult> setGlobalSpawn(Player player, Location location) {
        return setSpawnInternal(KEY_GLOBAL, SpawnType.GLOBAL, location, player.getUniqueId(), player.getName(), 0, "");
    }

    public CompletableFuture<SpawnResult> setFirstJoinSpawn(Player player, Location location) {
        return setSpawnInternal(KEY_FIRST_JOIN, SpawnType.FIRST_JOIN, location, player.getUniqueId(), player.getName(), 0, "");
    }

    public CompletableFuture<SpawnResult> setWorldSpawn(Player player, World world, Location location) {
        Objects.requireNonNull(world, "world cannot be null");
        String key = PREFIX_WORLD + world.getUID();
        return setSpawnInternal(key, SpawnType.WORLD, location, player.getUniqueId(), player.getName(), 0, "");
    }

    public CompletableFuture<SpawnResult> setGroupSpawn(Player player, String groupRankId, int priority, Location location) {
        if (groupRankId == null || groupRankId.isBlank()) {
            return CompletableFuture.completedFuture(SpawnResult.INVALID_NAME);
        }
        String normalizedRank = groupRankId.trim().toLowerCase(Locale.ROOT);
        String key = PREFIX_GROUP + normalizedRank;
        return setSpawnInternal(key, SpawnType.GROUP, location, player.getUniqueId(), player.getName(), priority, normalizedRank);
    }

    public CompletableFuture<SpawnResult> resetSpawn(String key) {
        if (key == null || key.isBlank()) {
            return CompletableFuture.completedFuture(SpawnResult.NOT_FOUND);
        }

        CompletableFuture<SpawnResult> resultFuture = new CompletableFuture<>();
        mutationPipelines.compute(key, (k, prevFuture) -> {
            CompletableFuture<Void> base = (prevFuture == null) ? CompletableFuture.completedFuture(null) : prevFuture;
            return base.thenComposeAsync(v -> {
                if (!cache.containsKey(key)) {
                    resultFuture.complete(SpawnResult.NOT_FOUND);
                    return CompletableFuture.completedFuture(null);
                }

                cache.remove(key);
                return storageService.deleteData("spawns", key)
                        .thenRun(() -> resultFuture.complete(SpawnResult.SUCCESS))
                        .exceptionally(ex -> {
                            logger.severe("Failed to delete spawn key " + key + ": " + ex.getMessage(), ex);
                            resultFuture.complete(SpawnResult.STORAGE_ERROR);
                            return null;
                        });
            }, ioExecutor);
        });

        return resultFuture;
    }

    private CompletableFuture<SpawnResult> setSpawnInternal(
            String key,
            SpawnType type,
            Location location,
            UUID creatorUuid,
            String creatorName,
            int priority,
            String groupRankId
    ) {
        Objects.requireNonNull(location, "location cannot be null");
        if (location.getWorld() == null) {
            return CompletableFuture.completedFuture(SpawnResult.INVALID_WORLD);
        }

        if (!ValidationUtils.isValidCoordinates(location.getX(), location.getY(), location.getZ())) {
            return CompletableFuture.completedFuture(SpawnResult.INVALID_COORDINATES);
        }

        SpawnPoint point = SpawnPoint.fromLocation(key, type, location, creatorUuid, creatorName, priority, groupRankId);

        CompletableFuture<SpawnResult> resultFuture = new CompletableFuture<>();
        mutationPipelines.compute(key, (k, prevFuture) -> {
            CompletableFuture<Void> base = (prevFuture == null) ? CompletableFuture.completedFuture(null) : prevFuture;
            return base.thenComposeAsync(v -> {
                cache.put(key, point);
                return storageService.saveData("spawns", key, point.serialize())
                        .thenRun(() -> resultFuture.complete(SpawnResult.SUCCESS))
                        .exceptionally(ex -> {
                            logger.severe("Failed to save spawn point " + key + ": " + ex.getMessage(), ex);
                            resultFuture.complete(SpawnResult.STORAGE_ERROR);
                            return null;
                        });
            }, ioExecutor);
        });

        return resultFuture;
    }

    public void invalidateCache() {
        cache.clear();
        init();
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void shutdown() {
        cache.clear();
        mutationPipelines.clear();
        ioExecutor.shutdown();
    }
}
