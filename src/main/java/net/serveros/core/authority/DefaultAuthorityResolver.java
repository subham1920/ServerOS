package net.serveros.core.authority;

import net.serveros.ServerOSPlugin;
import net.serveros.core.permission.PermissionService;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Default implementation of {@link AuthorityResolver} executing exact mathematical precedence:
 * Console (Integer.MAX_VALUE) > OP (1000) > max(serveros.authority.<N>) > RankService Weight > 0.
 * Completely independent of PlayerManagementModule.
 */
public class DefaultAuthorityResolver implements AuthorityResolver {

    private static final Pattern AUTHORITY_NODE_PATTERN = Pattern.compile("^serveros\\.authority\\.(\\d+)$", Pattern.CASE_INSENSITIVE);
    private final ServerOSPlugin plugin;

    public DefaultAuthorityResolver(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    @Override
    public int getAuthority(CommandSender sender) {
        if (sender == null) {
            return 0;
        }
        if (sender instanceof ConsoleCommandSender) {
            return Integer.MAX_VALUE;
        }
        if (sender instanceof Player player) {
            return getPlayerAuthority(player);
        }
        return 0;
    }

    @Override
    public int getAuthority(UUID playerUuid) {
        if (playerUuid == null) {
            return 0;
        }
        Player online = plugin.getServer().getPlayer(playerUuid);
        if (online != null) {
            return getPlayerAuthority(online);
        }

        if (plugin.getServer() != null) {
            OfflinePlayer offline = plugin.getServer().getOfflinePlayer(playerUuid);
            if (offline != null && offline.isOp()) {
                return 1000;
            }
        }

        // Check LuckPerms cached permissions if available
        if (plugin.getIntegrationService() != null && plugin.getIntegrationService().isIntegrationHooked("luckperms")) {
            try {
                net.luckperms.api.LuckPerms lp = net.luckperms.api.LuckPermsProvider.get();
                net.luckperms.api.model.user.User user = lp.getUserManager().getUser(playerUuid);
                if (user != null) {
                    var permData = user.getCachedData().getPermissionData();
                    int maxPermWeight = resolveMaxAuthorityFromMap(permData.getPermissionMap());
                    if (maxPermWeight > 0) {
                        return maxPermWeight;
                    }
                }
            } catch (Throwable ignored) {}
        }

        // Check RankService if RanksModule is enabled
        if (plugin.getModuleManager() != null) {
            var optRanks = plugin.getModuleManager().getModule("ranks");
            if (optRanks.isPresent() && optRanks.get() instanceof net.serveros.modules.ranks.RanksModule rankMod) {
                try {
                    var eff = rankMod.getRankService().getPlayerEffectiveRank(playerUuid).join();
                    if (eff != null && eff.weight() > 0) {
                        return eff.weight();
                    }
                } catch (Throwable ignored) {}
            }
        }

        return 0;
    }

    private int getPlayerAuthority(Player player) {
        if (player.isOp()) {
            return 1000;
        }

        // 1. Resolve highest numerical serveros.authority.<N> node
        int highestPerm = resolveMaxAuthorityFromPermissions(player);
        if (highestPerm > 0) {
            return highestPerm;
        }

        // 2. Query RankService if RanksModule is enabled
        if (plugin.getModuleManager() != null) {
            var optRanks = plugin.getModuleManager().getModule("ranks");
            if (optRanks.isPresent() && optRanks.get() instanceof net.serveros.modules.ranks.RanksModule rankMod) {
                try {
                    var eff = rankMod.getRankService().getPlayerEffectiveRank(player.getUniqueId()).join();
                    if (eff != null && eff.weight() > 0) {
                        return eff.weight();
                    }
                } catch (Throwable ignored) {}
            }
        }

        // 3. Fallback default group calculation via PermissionService
        PermissionService permService = plugin.getPermissionService();
        if (permService != null) {
            String group = permService.getPrimaryGroup(player);
            if (group != null) {
                String gLower = group.toLowerCase();
                if (gLower.contains("owner") || gLower.contains("admin")) return 900;
                if (gLower.contains("mod") || gLower.contains("staff")) return 500;
                if (gLower.contains("helper") || gLower.contains("guide")) return 250;
            }
        }

        return 0;
    }

    private int resolveMaxAuthorityFromPermissions(Player player) {
        int max = 0;
        for (PermissionAttachmentInfo info : player.getEffectivePermissions()) {
            if (!info.getValue()) continue;
            Matcher matcher = AUTHORITY_NODE_PATTERN.matcher(info.getPermission());
            if (matcher.matches()) {
                try {
                    int weight = Integer.parseInt(matcher.group(1));
                    if (weight > max) {
                        max = weight;
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        return max;
    }

    private int resolveMaxAuthorityFromMap(java.util.Map<String, Boolean> permMap) {
        if (permMap == null || permMap.isEmpty()) return 0;
        int max = 0;
        for (java.util.Map.Entry<String, Boolean> entry : permMap.entrySet()) {
            if (!Boolean.TRUE.equals(entry.getValue())) continue;
            Matcher matcher = AUTHORITY_NODE_PATTERN.matcher(entry.getKey());
            if (matcher.matches()) {
                try {
                    int weight = Integer.parseInt(matcher.group(1));
                    if (weight > max) {
                        max = weight;
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        return max;
    }
}
