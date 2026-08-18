package net.serveros.modules.ranks.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.modules.ranks.model.EffectivePermission;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.provider.RankProvider;
import org.bukkit.command.CommandSender;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Primary rank service coordinating rank providers, caching effective ranks,
 * and dispatching rank mutations with validation.
 */
public class RankService {

    private final ServerOSPlugin plugin;
    private final RankAuthorizationService authorizationService;
    private final ServerOSLogger logger = new ServerOSLogger("Ranks");
    private final Map<UUID, EffectiveRank> effectiveRankCache = new ConcurrentHashMap<>();

    private RankProvider provider;

    public RankService(ServerOSPlugin plugin, RankAuthorizationService authorizationService, RankProvider initialProvider) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
        this.provider = Objects.requireNonNull(initialProvider, "initialProvider cannot be null");
    }

    public RankProvider getProvider() {
        return provider;
    }

    public void setProvider(RankProvider provider) {
        this.provider = Objects.requireNonNull(provider, "provider cannot be null");
        invalidateAllCaches();
        logger.info("Switched active rank provider to: " + provider.getProviderName());
    }

    public String getProviderName() {
        return provider.getProviderName();
    }

    public CompletableFuture<List<Rank>> getRanks() {
        return provider.getRanks();
    }

    public CompletableFuture<Optional<Rank>> getRank(String rankId) {
        return provider.getRank(rankId);
    }

    public CompletableFuture<Boolean> createRank(Rank rank, CommandSender actor) {
        if (rank == null) return CompletableFuture.completedFuture(false);
        if (!authorizationService.canCreateRank(actor, rank.weight())) {
            plugin.getMessageService().send(actor, "ranks.hierarchy.cannot-create-higher-rank");
            return CompletableFuture.completedFuture(false);
        }
        return provider.createRank(rank, actor).thenApply(success -> {
            if (success) invalidateAllCaches();
            return success;
        });
    }

    public CompletableFuture<Boolean> updateRank(Rank rank, CommandSender actor) {
        if (rank == null) return CompletableFuture.completedFuture(false);
        if (!authorizationService.canEditRank(actor, rank.weight())) {
            plugin.getMessageService().send(actor, "ranks.hierarchy.cannot-edit-higher-rank");
            return CompletableFuture.completedFuture(false);
        }
        return provider.updateRank(rank, actor).thenApply(success -> {
            if (success) invalidateAllCaches();
            return success;
        });
    }

    public CompletableFuture<Boolean> deleteRank(String rankId, String migrationRankId, CommandSender actor) {
        if (rankId == null) return CompletableFuture.completedFuture(false);
        return getRank(rankId).thenCompose(optRank -> {
            if (optRank.isEmpty()) return CompletableFuture.completedFuture(false);
            Rank rank = optRank.get();

            if (!authorizationService.canDeleteRank(actor, rank.weight())) {
                plugin.getMessageService().send(actor, "ranks.hierarchy.cannot-delete-higher-rank");
                return CompletableFuture.completedFuture(false);
            }

            return provider.deleteRank(rankId, migrationRankId, actor).thenApply(success -> {
                if (success) invalidateAllCaches();
                return success;
            });
        });
    }

    public CompletableFuture<EffectiveRank> getPlayerEffectiveRank(UUID playerUuid) {
        if (playerUuid == null) return CompletableFuture.completedFuture(EffectiveRank.defaults(getProviderName()));

        EffectiveRank cached = effectiveRankCache.get(playerUuid);
        if (cached != null && !cached.isExpired()) {
            return CompletableFuture.completedFuture(cached);
        }

        return provider.getPlayerEffectiveRank(playerUuid).thenApply(eff -> {
            if (eff != null) {
                effectiveRankCache.put(playerUuid, eff);
            }
            return eff;
        });
    }

    public CompletableFuture<Boolean> setPlayerRank(UUID playerUuid, String rankId, long durationMillis, CommandSender actor) {
        if (playerUuid == null || rankId == null) return CompletableFuture.completedFuture(false);

        return getRank(rankId).thenCompose(optRank -> {
            int rankWeight = optRank.map(Rank::weight).orElse(0);

            if (!authorizationService.canAssignRank(actor, playerUuid, rankWeight)) {
                plugin.getMessageService().send(actor, "ranks.hierarchy.cannot-assign-higher-rank");
                return CompletableFuture.completedFuture(false);
            }

            return provider.setPlayerRank(playerUuid, rankId, durationMillis, actor).thenApply(success -> {
                if (success) invalidatePlayerCache(playerUuid);
                return success;
            });
        });
    }

    public CompletableFuture<Boolean> removePlayerRank(UUID playerUuid, String rankId, CommandSender actor) {
        if (playerUuid == null) return CompletableFuture.completedFuture(false);

        return getPlayerEffectiveRank(playerUuid).thenCompose(eff -> {
            if (!authorizationService.canRemoveRank(actor, playerUuid, eff.weight())) {
                plugin.getMessageService().send(actor, "ranks.hierarchy.cannot-remove-higher-rank");
                return CompletableFuture.completedFuture(false);
            }

            return provider.removePlayerRank(playerUuid, rankId, actor).thenApply(success -> {
                if (success) invalidatePlayerCache(playerUuid);
                return success;
            });
        });
    }

    public CompletableFuture<Map<String, Boolean>> getUserPermissions(UUID playerUuid) {
        return provider.getUserPermissions(playerUuid);
    }

    public CompletableFuture<Boolean> setUserPermission(UUID playerUuid, String node, boolean value, CommandSender actor) {
        if (!authorizationService.canEditUserPermissions(actor, playerUuid)) {
            plugin.getMessageService().send(actor, "ranks.hierarchy.cannot-edit-user-permissions");
            return CompletableFuture.completedFuture(false);
        }
        return provider.setUserPermission(playerUuid, node, value, actor).thenApply(success -> {
            if (success) invalidatePlayerCache(playerUuid);
            return success;
        });
    }

    public CompletableFuture<Boolean> unsetUserPermission(UUID playerUuid, String node, CommandSender actor) {
        if (!authorizationService.canEditUserPermissions(actor, playerUuid)) {
            plugin.getMessageService().send(actor, "ranks.hierarchy.cannot-edit-user-permissions");
            return CompletableFuture.completedFuture(false);
        }
        return provider.unsetUserPermission(playerUuid, node, actor).thenApply(success -> {
            if (success) invalidatePlayerCache(playerUuid);
            return success;
        });
    }

    public CompletableFuture<List<EffectivePermission>> getEffectivePermissions(UUID playerUuid) {
        return provider.getEffectivePermissions(playerUuid);
    }

    public EffectiveRank getCachedPlayerEffectiveRank(UUID playerUuid) {
        if (playerUuid == null) return EffectiveRank.defaults(getProviderName());
        EffectiveRank cached = effectiveRankCache.get(playerUuid);
        if (cached != null && !cached.isExpired()) {
            return cached;
        }
        return EffectiveRank.defaults(getProviderName());
    }

    public boolean hasPermission(CommandSender sender, String permission) {
        return provider.hasPermission(sender, permission);
    }

    public boolean hasPermission(UUID playerUuid, String permission) {
        if (playerUuid == null || permission == null) return false;
        return provider.hasPermission(playerUuid, permission);
    }

    public void invalidatePlayerCache(UUID playerUuid) {
        if (playerUuid != null) {
            effectiveRankCache.remove(playerUuid);
        }
    }

    public void invalidateAllCaches() {
        effectiveRankCache.clear();
    }

    public void shutdown() {
        effectiveRankCache.clear();
        if (provider != null) {
            provider.shutdown();
        }
    }
}
