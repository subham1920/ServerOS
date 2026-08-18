package net.serveros.modules.ranks.provider;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.group.Group;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.NodeType;
import net.luckperms.api.node.types.InheritanceNode;
import net.luckperms.api.node.types.PermissionNode;
import net.luckperms.api.query.QueryOptions;
import net.luckperms.api.util.Tristate;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.EffectivePermission;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.model.PermissionOrigin;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.RankAuditService;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Native LuckPerms 5.5 Rank Provider implementation using official LuckPerms APIs without reflection.
 */
public class LuckPermsRankProvider implements RankProvider {

    private final ServerOSPlugin plugin;
    private final LuckPerms luckPerms;
    private final RankAuditService auditService;

    public LuckPermsRankProvider(ServerOSPlugin plugin, RankAuditService auditService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.luckPerms = LuckPermsProvider.get();
        this.auditService = auditService;
    }

    public LuckPermsRankProvider(ServerOSPlugin plugin, LuckPerms luckPerms, RankAuditService auditService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.luckPerms = Objects.requireNonNull(luckPerms, "luckPerms cannot be null");
        this.auditService = auditService;
    }

    @Override
    public String getProviderName() {
        return "LuckPerms";
    }

    @Override
    public CompletableFuture<List<Rank>> getRanks() {
        return CompletableFuture.supplyAsync(() -> {
            List<Rank> list = new ArrayList<>();
            for (Group group : luckPerms.getGroupManager().getLoadedGroups()) {
                list.add(convertGroupToRank(group));
            }
            list.sort((a, b) -> Integer.compare(b.weight(), a.weight()));
            return Collections.unmodifiableList(list);
        });
    }

    @Override
    public CompletableFuture<Optional<Rank>> getRank(String rankId) {
        if (rankId == null) return CompletableFuture.completedFuture(Optional.empty());
        return CompletableFuture.supplyAsync(() -> {
            Group group = luckPerms.getGroupManager().getGroup(rankId.toLowerCase().trim());
            return Optional.ofNullable(group != null ? convertGroupToRank(group) : null);
        });
    }

    @Override
    public CompletableFuture<Boolean> createRank(Rank rank, CommandSender actor) {
        if (rank == null) return CompletableFuture.completedFuture(false);
        return luckPerms.getGroupManager().createAndLoadGroup(rank.id()).thenApply(group -> {
            if (rank.weight() > 0) {
                group.data().add(net.luckperms.api.node.types.WeightNode.builder(rank.weight()).build());
            }
            if (!rank.prefix().isBlank()) {
                group.data().add(net.luckperms.api.node.types.PrefixNode.builder(rank.prefix(), rank.weight()).build());
            }
            if (!rank.suffix().isBlank()) {
                group.data().add(net.luckperms.api.node.types.SuffixNode.builder(rank.suffix(), rank.weight()).build());
            }
            luckPerms.getGroupManager().saveGroup(group);
            auditService.log(actor, rank.id(), "LUCKPERMS_GROUP_CREATED", "none", rank.displayName());
            return true;
        });
    }

    @Override
    public CompletableFuture<Boolean> updateRank(Rank rank, CommandSender actor) {
        if (rank == null) return CompletableFuture.completedFuture(false);
        Group group = luckPerms.getGroupManager().getGroup(rank.id());
        if (group == null) return CompletableFuture.completedFuture(false);

        return CompletableFuture.supplyAsync(() -> {
            group.data().clear(NodeType.WEIGHT::matches);
            group.data().add(net.luckperms.api.node.types.WeightNode.builder(rank.weight()).build());

            if (!rank.prefix().isBlank()) {
                group.data().clear(NodeType.PREFIX::matches);
                group.data().add(net.luckperms.api.node.types.PrefixNode.builder(rank.prefix(), rank.weight()).build());
            }
            if (!rank.suffix().isBlank()) {
                group.data().clear(NodeType.SUFFIX::matches);
                group.data().add(net.luckperms.api.node.types.SuffixNode.builder(rank.suffix(), rank.weight()).build());
            }

            luckPerms.getGroupManager().saveGroup(group);
            auditService.log(actor, rank.id(), "LUCKPERMS_GROUP_UPDATED", "none", rank.displayName());
            return true;
        });
    }

    @Override
    public CompletableFuture<Boolean> deleteRank(String rankId, String migrationRankId, CommandSender actor) {
        if (rankId == null) return CompletableFuture.completedFuture(false);
        Group group = luckPerms.getGroupManager().getGroup(rankId.toLowerCase().trim());
        if (group == null) return CompletableFuture.completedFuture(false);

        return luckPerms.getGroupManager().deleteGroup(group).thenApply(v -> {
            auditService.log(actor, rankId, "LUCKPERMS_GROUP_DELETED", rankId, "none");
            return true;
        });
    }

    @Override
    public CompletableFuture<EffectiveRank> getPlayerEffectiveRank(UUID playerUuid) {
        if (playerUuid == null) return CompletableFuture.completedFuture(EffectiveRank.defaults("LuckPerms"));

        return luckPerms.getUserManager().loadUser(playerUuid).thenApply(user -> {
            if (user == null) return EffectiveRank.defaults("LuckPerms");

            QueryOptions queryOptions = luckPerms.getContextManager().getStaticQueryOptions();
            var metaData = user.getCachedData().getMetaData(queryOptions);

            String primaryGroup = user.getPrimaryGroup();
            Group group = luckPerms.getGroupManager().getGroup(primaryGroup);

            int weight = (group != null && group.getWeight().isPresent()) ? group.getWeight().getAsInt() : 0;
            String prefix = metaData.getPrefix() != null ? metaData.getPrefix() : "";
            String suffix = metaData.getSuffix() != null ? metaData.getSuffix() : "";
            String displayName = (group != null && group.getDisplayName() != null) ? group.getDisplayName() : primaryGroup;

            boolean isTemp = false;
            long expiration = 0L;

            // Check if user has temporary inheritance node
            for (InheritanceNode node : user.getNodes(NodeType.INHERITANCE)) {
                if (node.getGroupName().equalsIgnoreCase(primaryGroup) && node.hasExpiry()) {
                    isTemp = true;
                    Instant expInstant = node.getExpiry();
                    if (expInstant != null) {
                        expiration = expInstant.toEpochMilli();
                    }
                    break;
                }
            }

            Map<String, String> metaMap = new LinkedHashMap<>();
            for (Map.Entry<String, List<String>> entry : metaData.getMeta().entrySet()) {
                if (!entry.getValue().isEmpty()) {
                    metaMap.put(entry.getKey(), entry.getValue().getFirst());
                }
            }

            return new EffectiveRank(
                    "LuckPerms",
                    primaryGroup,
                    displayName,
                    weight,
                    prefix,
                    suffix,
                    metaMap,
                    isTemp,
                    expiration
            );
        });
    }

    @Override
    public CompletableFuture<Boolean> setPlayerRank(UUID playerUuid, String rankId, long durationMillis, CommandSender actor) {
        if (playerUuid == null || rankId == null) return CompletableFuture.completedFuture(false);

        return luckPerms.getUserManager().loadUser(playerUuid).thenCompose(user -> {
            if (user == null) return CompletableFuture.completedFuture(false);

            user.setPrimaryGroup(rankId.toLowerCase().trim());

            var builder = InheritanceNode.builder(rankId.toLowerCase().trim());
            if (durationMillis > 0) {
                builder.expiry(Duration.ofMillis(durationMillis));
            }
            user.data().add(builder.build());

            auditService.log(actor, playerUuid.toString(), "LUCKPERMS_RANK_ASSIGNED", "none",
                    rankId + (durationMillis > 0 ? " (temp:" + (durationMillis / 1000) + "s)" : ""));

            return luckPerms.getUserManager().saveUser(user).thenApply(v -> true);
        });
    }

    @Override
    public CompletableFuture<Boolean> removePlayerRank(UUID playerUuid, String rankId, CommandSender actor) {
        if (playerUuid == null || rankId == null) return CompletableFuture.completedFuture(false);

        return luckPerms.getUserManager().loadUser(playerUuid).thenCompose(user -> {
            if (user == null) return CompletableFuture.completedFuture(false);

            user.data().remove(InheritanceNode.builder(rankId.toLowerCase().trim()).build());
            auditService.log(actor, playerUuid.toString(), "LUCKPERMS_RANK_REMOVED", rankId, "default");

            return luckPerms.getUserManager().saveUser(user).thenApply(v -> true);
        });
    }

    @Override
    public CompletableFuture<Map<String, Boolean>> getUserPermissions(UUID playerUuid) {
        if (playerUuid == null) return CompletableFuture.completedFuture(Collections.emptyMap());

        return luckPerms.getUserManager().loadUser(playerUuid).thenApply(user -> {
            if (user == null) return Collections.emptyMap();

            Map<String, Boolean> map = new LinkedHashMap<>();
            for (PermissionNode node : user.getNodes(NodeType.PERMISSION)) {
                map.put(node.getPermission(), node.getValue());
            }
            return Collections.unmodifiableMap(map);
        });
    }

    @Override
    public CompletableFuture<Boolean> setUserPermission(UUID playerUuid, String node, boolean value, CommandSender actor) {
        if (playerUuid == null || node == null) return CompletableFuture.completedFuture(false);

        return luckPerms.getUserManager().loadUser(playerUuid).thenCompose(user -> {
            if (user == null) return CompletableFuture.completedFuture(false);

            user.data().add(PermissionNode.builder(node).value(value).build());
            auditService.log(actor, playerUuid.toString(), value ? "LUCKPERMS_PERM_GRANTED" : "LUCKPERMS_PERM_DENIED", "none", node);

            return luckPerms.getUserManager().saveUser(user).thenApply(v -> true);
        });
    }

    @Override
    public CompletableFuture<Boolean> unsetUserPermission(UUID playerUuid, String node, CommandSender actor) {
        if (playerUuid == null || node == null) return CompletableFuture.completedFuture(false);

        return luckPerms.getUserManager().loadUser(playerUuid).thenCompose(user -> {
            if (user == null) return CompletableFuture.completedFuture(false);

            user.data().remove(PermissionNode.builder(node).build());
            auditService.log(actor, playerUuid.toString(), "LUCKPERMS_PERM_UNSET", node, "none");

            return luckPerms.getUserManager().saveUser(user).thenApply(v -> true);
        });
    }

    @Override
    public CompletableFuture<List<EffectivePermission>> getEffectivePermissions(UUID playerUuid) {
        if (playerUuid == null) return CompletableFuture.completedFuture(Collections.emptyList());

        return luckPerms.getUserManager().loadUser(playerUuid).thenApply(user -> {
            if (user == null) return Collections.emptyList();

            QueryOptions queryOptions = luckPerms.getContextManager().getStaticQueryOptions();
            var permData = user.getCachedData().getPermissionData(queryOptions);

            List<EffectivePermission> list = new ArrayList<>();
            for (Map.Entry<String, Boolean> entry : permData.getPermissionMap().entrySet()) {
                list.add(new EffectivePermission(
                        entry.getKey(),
                        entry.getValue(),
                        PermissionOrigin.LUCKPERMS,
                        "LuckPerms (" + user.getPrimaryGroup() + ")"
                ));
            }
            return Collections.unmodifiableList(list);
        });
    }

    @Override
    public boolean hasPermission(CommandSender sender, String permission) {
        if (sender == null || permission == null) return false;
        if (sender instanceof Player player) {
            User user = luckPerms.getUserManager().getUser(player.getUniqueId());
            if (user != null) {
                QueryOptions queryOptions = luckPerms.getContextManager().getQueryOptions(player);
                Tristate result = user.getCachedData().getPermissionData(queryOptions).checkPermission(permission);
                if (result != Tristate.UNDEFINED) {
                    return result.asBoolean();
                }
            }
        }
        return sender.hasPermission(permission);
    }

    @Override
    public boolean hasPermission(UUID playerUuid, String permission) {
        if (playerUuid == null || permission == null) return false;
        try {
            User user = luckPerms.getUserManager().getUser(playerUuid);
            if (user != null) {
                Tristate result = user.getCachedData().getPermissionData().checkPermission(permission);
                if (result != Tristate.UNDEFINED) {
                    return result.asBoolean();
                }
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private Rank convertGroupToRank(Group group) {
        int weight = group.getWeight().isPresent() ? group.getWeight().getAsInt() : 0;
        String displayName = group.getDisplayName() != null ? group.getDisplayName() : group.getName();

        Set<String> parents = new LinkedHashSet<>();
        Map<String, Boolean> perms = new LinkedHashMap<>();

        for (Node node : group.getNodes()) {
            if (node instanceof InheritanceNode inh) {
                parents.add(inh.getGroupName());
            } else if (node instanceof PermissionNode pn) {
                perms.put(pn.getPermission(), pn.getValue());
            }
        }

        return new Rank(
                group.getName(),
                displayName,
                "",
                "",
                weight,
                "<white>",
                parents,
                perms,
                group.getName().equalsIgnoreCase("default"),
                System.currentTimeMillis(),
                System.currentTimeMillis()
        );
    }

    @Override
    public void shutdown() {
        // No threads to kill; managed by LuckPerms lifecycle
    }
}
