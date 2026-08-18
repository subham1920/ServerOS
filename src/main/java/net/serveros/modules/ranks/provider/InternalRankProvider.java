package net.serveros.modules.ranks.provider;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.ranks.model.*;
import net.serveros.modules.ranks.service.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Standalone Internal Rank Provider implementation using ServerOS StorageService and DAG engine.
 */
public class InternalRankProvider implements RankProvider {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final InternalPermissionEngine permissionEngine;
    private final RankInheritanceEngine inheritanceEngine;
    private final RankExpirationService expirationService;
    private final RankAuditService auditService;
    private final UserPermissionService userPermissionService;

    private final ServerOSLogger logger = new ServerOSLogger("Ranks:Internal");
    private final Map<String, Rank> ranksCache = new ConcurrentHashMap<>();
    private final Map<UUID, RankAssignment> assignmentsCache = new ConcurrentHashMap<>();
    private final ExecutorService ioExecutor = Executors.newVirtualThreadPerTaskExecutor();

    public InternalRankProvider(
            ServerOSPlugin plugin,
            InternalPermissionEngine permissionEngine,
            RankInheritanceEngine inheritanceEngine,
            RankExpirationService expirationService,
            RankAuditService auditService,
            UserPermissionService userPermissionService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.permissionEngine = permissionEngine;
        this.inheritanceEngine = inheritanceEngine;
        this.expirationService = expirationService;
        this.auditService = auditService;
        this.userPermissionService = userPermissionService;

        expirationService.setOnExpireCallback(this::handleAssignmentExpired);
    }

    public CompletableFuture<Void> init() {
        return loadAllRanks().thenCompose(v -> {
            if (ranksCache.isEmpty()) {
                Rank def = Rank.createDefault();
                ranksCache.put(def.id(), def);
                return storageService.saveData("ranks", def.id(), def.serialize())
                        .thenRun(() -> logger.info("Initialized default internal rank: " + def.id()));
            }
            return CompletableFuture.completedFuture(null);
        });
    }

    @SuppressWarnings("unchecked")
    private CompletableFuture<Void> loadAllRanks() {
        return storageService.listKeys("ranks").thenComposeAsync(keys -> {
            if (keys.isEmpty()) {
                return CompletableFuture.completedFuture(null);
            }
            List<CompletableFuture<Void>> futures = new ArrayList<>();
            for (String key : keys) {
                CompletableFuture<Void> loadFuture = storageService.loadData("ranks", key).thenAccept(opt -> {
                    opt.ifPresent(map -> {
                        Rank r = Rank.deserialize(map);
                        if (r != null) {
                            ranksCache.put(r.id(), r);
                        }
                    });
                });
                futures.add(loadFuture);
            }
            return CompletableFuture.allOf(futures.toArray(new CompletableFuture[0]));
        }, ioExecutor);
    }

    @Override
    public String getProviderName() {
        return "Internal";
    }

    @Override
    public CompletableFuture<List<Rank>> getRanks() {
        List<Rank> list = new ArrayList<>(ranksCache.values());
        list.sort((a, b) -> Integer.compare(b.weight(), a.weight()));
        return CompletableFuture.completedFuture(Collections.unmodifiableList(list));
    }

    @Override
    public CompletableFuture<Optional<Rank>> getRank(String rankId) {
        if (rankId == null) return CompletableFuture.completedFuture(Optional.empty());
        Rank rank = ranksCache.get(rankId.toLowerCase().trim());
        return CompletableFuture.completedFuture(Optional.ofNullable(rank));
    }

    @Override
    public CompletableFuture<Boolean> createRank(Rank rank, CommandSender actor) {
        if (rank == null || ranksCache.containsKey(rank.id())) {
            return CompletableFuture.completedFuture(false);
        }

        ranksCache.put(rank.id(), rank);
        auditService.log(actor, rank.id(), "RANK_CREATED", "none", rank.displayName());

        return storageService.saveData("ranks", rank.id(), rank.serialize()).thenApply(v -> true);
    }

    @Override
    public CompletableFuture<Boolean> updateRank(Rank rank, CommandSender actor) {
        if (rank == null) return CompletableFuture.completedFuture(false);

        Rank old = ranksCache.get(rank.id());
        ranksCache.put(rank.id(), rank);
        auditService.log(actor, rank.id(), "RANK_UPDATED", old != null ? old.displayName() : "none", rank.displayName());

        return storageService.saveData("ranks", rank.id(), rank.serialize()).thenApply(v -> true);
    }

    @Override
    public CompletableFuture<Boolean> deleteRank(String rankId, String migrationRankId, CommandSender actor) {
        if (rankId == null) return CompletableFuture.completedFuture(false);
        String id = rankId.toLowerCase().trim();

        Rank target = ranksCache.get(id);
        if (target == null || target.isDefault() || id.equalsIgnoreCase("default")) {
            return CompletableFuture.completedFuture(false); // Cannot delete default rank
        }

        // Migrate any active members in-memory
        String replacement = (migrationRankId != null && ranksCache.containsKey(migrationRankId.toLowerCase().trim()))
                ? migrationRankId.toLowerCase().trim()
                : "default";

        for (Map.Entry<UUID, RankAssignment> entry : assignmentsCache.entrySet()) {
            if (entry.getValue().rankId().equalsIgnoreCase(id)) {
                RankAssignment migrated = new RankAssignment(entry.getKey(), replacement, System.currentTimeMillis(), 0L, "CONSOLE", "System Migration");
                assignmentsCache.put(entry.getKey(), migrated);
                storageService.saveData("rank-assignments", entry.getKey().toString(), migrated.serialize());
            }
        }

        // Remove from parents of other ranks
        for (Rank r : ranksCache.values()) {
            if (r.parents().contains(id)) {
                Set<String> newParents = new LinkedHashSet<>(r.parents());
                newParents.remove(id);
                Rank updated = r.withParents(newParents);
                ranksCache.put(updated.id(), updated);
                storageService.saveData("ranks", updated.id(), updated.serialize());
            }
        }

        ranksCache.remove(id);
        auditService.log(actor, id, "RANK_DELETED", target.displayName(), "migrated_to:" + replacement);

        return storageService.deleteData("ranks", id);
    }

    @Override
    public CompletableFuture<EffectiveRank> getPlayerEffectiveRank(UUID playerUuid) {
        if (playerUuid == null) return CompletableFuture.completedFuture(EffectiveRank.defaults("Internal"));

        RankAssignment assignment = assignmentsCache.get(playerUuid);
        if (assignment != null && !assignment.isExpired()) {
            Rank rank = ranksCache.get(assignment.rankId());
            if (rank != null) {
                return CompletableFuture.completedFuture(new EffectiveRank(
                        "Internal",
                        rank.id(),
                        rank.displayName(),
                        rank.weight(),
                        rank.prefix(),
                        rank.suffix(),
                        Collections.emptyMap(),
                        !assignment.isPermanent(),
                        assignment.expirationTimestamp()
                ));
            }
        }

        // Load from storage if not cached
        return storageService.loadData("rank-assignments", playerUuid.toString()).thenApplyAsync(optData -> {
            if (optData.isPresent()) {
                RankAssignment loaded = RankAssignment.deserialize(optData.get());
                if (loaded != null && !loaded.isExpired()) {
                    assignmentsCache.put(playerUuid, loaded);
                    expirationService.registerAssignment(loaded);
                    Rank rank = ranksCache.get(loaded.rankId());
                    if (rank != null) {
                        return new EffectiveRank(
                                "Internal",
                                rank.id(),
                                rank.displayName(),
                                rank.weight(),
                                rank.prefix(),
                                rank.suffix(),
                                Collections.emptyMap(),
                                !loaded.isPermanent(),
                                loaded.expirationTimestamp()
                        );
                    }
                }
            }

            // Fallback to default rank
            Rank def = getDefaultRank();
            return new EffectiveRank(
                    "Internal",
                    def.id(),
                    def.displayName(),
                    def.weight(),
                    def.prefix(),
                    def.suffix(),
                    Collections.emptyMap(),
                    false,
                    0
            );
        }, ioExecutor);
    }

    @Override
    public CompletableFuture<Boolean> setPlayerRank(UUID playerUuid, String rankId, long durationMillis, CommandSender actor) {
        if (playerUuid == null || rankId == null) return CompletableFuture.completedFuture(false);
        String id = rankId.toLowerCase().trim();
        if (!ranksCache.containsKey(id)) return CompletableFuture.completedFuture(false);

        long now = System.currentTimeMillis();
        long expire = durationMillis > 0 ? (now + durationMillis) : 0L;

        String actorUuid = (actor instanceof Player p) ? p.getUniqueId().toString() : "CONSOLE";
        String actorName = (actor != null) ? actor.getName() : "Console";

        RankAssignment old = assignmentsCache.get(playerUuid);
        RankAssignment assignment = new RankAssignment(playerUuid, id, now, expire, actorUuid, actorName);

        assignmentsCache.put(playerUuid, assignment);
        expirationService.registerAssignment(assignment);

        auditService.log(actor, playerUuid.toString(), "RANK_ASSIGNED",
                old != null ? old.rankId() : "default", id + (expire > 0 ? " (temp:" + (durationMillis / 1000) + "s)" : ""));

        return storageService.saveData("rank-assignments", playerUuid.toString(), assignment.serialize()).thenApply(v -> true);
    }

    @Override
    public CompletableFuture<Boolean> removePlayerRank(UUID playerUuid, String rankId, CommandSender actor) {
        if (playerUuid == null) return CompletableFuture.completedFuture(false);

        RankAssignment old = assignmentsCache.remove(playerUuid);
        expirationService.removeAssignment(playerUuid);

        auditService.log(actor, playerUuid.toString(), "RANK_REMOVED", old != null ? old.rankId() : "none", "default");

        return storageService.deleteData("rank-assignments", playerUuid.toString());
    }

    @Override
    public CompletableFuture<Map<String, Boolean>> getUserPermissions(UUID playerUuid) {
        return userPermissionService.getUserPermissions(playerUuid);
    }

    @Override
    public CompletableFuture<Boolean> setUserPermission(UUID playerUuid, String node, boolean value, CommandSender actor) {
        auditService.log(actor, playerUuid.toString(), value ? "USER_PERM_GRANTED" : "USER_PERM_DENIED", "none", node);
        return userPermissionService.setUserPermission(playerUuid, node, value);
    }

    @Override
    public CompletableFuture<Boolean> unsetUserPermission(UUID playerUuid, String node, CommandSender actor) {
        auditService.log(actor, playerUuid.toString(), "USER_PERM_UNSET", node, "none");
        return userPermissionService.unsetUserPermission(playerUuid, node);
    }

    @Override
    public CompletableFuture<List<EffectivePermission>> getEffectivePermissions(UUID playerUuid) {
        return getPlayerEffectiveRank(playerUuid).thenCompose(eff -> {
            Rank primaryRank = ranksCache.get(eff.primaryGroupId());
            Rank defaultRank = getDefaultRank();
            return userPermissionService.getUserPermissions(playerUuid).thenApply(userOverrides ->
                    permissionEngine.resolveEffectivePermissions(userOverrides, primaryRank, defaultRank, ranksCache)
            );
        });
    }

    @Override
    public boolean hasPermission(CommandSender sender, String permission) {
        if (sender == null || permission == null) return false;
        if (!(sender instanceof Player player)) {
            return sender.isOp() || sender.hasPermission(permission);
        }

        UUID uuid = player.getUniqueId();
        RankAssignment assignment = assignmentsCache.get(uuid);
        Rank primaryRank = (assignment != null) ? ranksCache.get(assignment.rankId()) : null;
        Rank defaultRank = getDefaultRank();
        Map<String, Boolean> userOverrides = userPermissionService.getCachedUserPermissions(uuid);

        return permissionEngine.checkPermission(player, permission, userOverrides, primaryRank, defaultRank, ranksCache);
    }

    @Override
    public boolean hasPermission(UUID playerUuid, String permission) {
        if (playerUuid == null || permission == null) return false;
        RankAssignment assignment = assignmentsCache.get(playerUuid);
        Rank primaryRank = (assignment != null) ? ranksCache.get(assignment.rankId()) : null;
        Rank defaultRank = getDefaultRank();
        Map<String, Boolean> userOverrides = userPermissionService.getCachedUserPermissions(playerUuid);

        return permissionEngine.checkPermission(null, permission, userOverrides, primaryRank, defaultRank, ranksCache);
    }

    public Rank getDefaultRank() {
        for (Rank r : ranksCache.values()) {
            if (r.isDefault()) return r;
        }
        Rank fallback = ranksCache.get("default");
        return fallback != null ? fallback : Rank.createDefault();
    }

    private void handleAssignmentExpired(UUID playerUuid) {
        assignmentsCache.remove(playerUuid);
        storageService.deleteData("rank-assignments", playerUuid.toString());
        logger.info("Temporary rank assignment expired for player " + playerUuid);
    }

    @Override
    public void shutdown() {
        ranksCache.clear();
        assignmentsCache.clear();
        ioExecutor.shutdown();
    }
}
