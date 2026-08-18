package net.serveros.modules.ranks.provider;

import net.serveros.modules.ranks.model.EffectivePermission;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.model.Rank;
import org.bukkit.command.CommandSender;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Standard contract for rank and permission backend providers (Internal vs LuckPerms).
 */
public interface RankProvider {

    String getProviderName();

    CompletableFuture<List<Rank>> getRanks();

    CompletableFuture<Optional<Rank>> getRank(String rankId);

    CompletableFuture<Boolean> createRank(Rank rank, CommandSender actor);

    CompletableFuture<Boolean> updateRank(Rank rank, CommandSender actor);

    CompletableFuture<Boolean> deleteRank(String rankId, String migrationRankId, CommandSender actor);

    CompletableFuture<EffectiveRank> getPlayerEffectiveRank(UUID playerUuid);

    CompletableFuture<Boolean> setPlayerRank(UUID playerUuid, String rankId, long durationMillis, CommandSender actor);

    CompletableFuture<Boolean> removePlayerRank(UUID playerUuid, String rankId, CommandSender actor);

    CompletableFuture<Map<String, Boolean>> getUserPermissions(UUID playerUuid);

    CompletableFuture<Boolean> setUserPermission(UUID playerUuid, String node, boolean value, CommandSender actor);

    CompletableFuture<Boolean> unsetUserPermission(UUID playerUuid, String node, CommandSender actor);

    CompletableFuture<List<EffectivePermission>> getEffectivePermissions(UUID playerUuid);

    boolean hasPermission(CommandSender sender, String permission);

    boolean hasPermission(UUID playerUuid, String permission);

    void shutdown();
}
