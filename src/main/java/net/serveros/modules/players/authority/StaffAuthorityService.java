package net.serveros.modules.players.authority;

import net.serveros.ServerOSPlugin;
import net.serveros.core.permission.PermissionService;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;

/**
 * Service managing staff authority hierarchy checks to prevent lower-ranked staff
 * from punishing equal or higher-ranked staff members.
 */
public class StaffAuthorityService {

    private final ServerOSPlugin plugin;

    public StaffAuthorityService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    /**
     * Resolves the numeric staff authority score for a command sender.
     * Console always returns Integer.MAX_VALUE.
     *
     * @param sender The command sender
     * @return Authority weight
     */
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

    /**
     * Resolves the numeric staff authority for a player UUID (online or offline).
     *
     * @param playerUuid Player UUID
     * @return Authority weight
     */
    public int getAuthority(UUID playerUuid) {
        if (playerUuid == null) {
            return 0;
        }
        Player online = plugin.getServer().getPlayer(playerUuid);
        if (online != null) {
            return getPlayerAuthority(online);
        }
        // For offline player, resolve weight from RankService if available
        if (plugin.getModuleManager() != null) {
            var optRanks = plugin.getModuleManager().getModule("ranks");
            if (optRanks.isPresent() && optRanks.get() instanceof net.serveros.modules.ranks.RanksModule rankMod) {
                try {
                    var eff = rankMod.getRankService().getPlayerEffectiveRank(playerUuid).join();
                    if (eff != null && eff.weight() > 0) {
                        return eff.weight();
                    }
                } catch (Exception ignored) {}
            }
        }
        return 0;
    }

    private int getPlayerAuthority(Player player) {
        if (player.isOp()) {
            return 1000;
        }

        // Check if RanksModule is active for exact weight resolution
        if (plugin.getModuleManager() != null) {
            var optRanks = plugin.getModuleManager().getModule("ranks");
            if (optRanks.isPresent() && optRanks.get() instanceof net.serveros.modules.ranks.RanksModule rankMod) {
                try {
                    var eff = rankMod.getRankService().getPlayerEffectiveRank(player.getUniqueId()).join();
                    if (eff != null && eff.weight() > 0) {
                        return eff.weight();
                    }
                } catch (Exception ignored) {}
            }
        }

        PermissionService permService = plugin.getPermissionService();

        // Check for explicit authority permission node serveros.authority.<N>
        for (int weight = 1000; weight >= 1; weight -= 10) {
            if (permService.hasPermission(player, "serveros.authority." + weight)) {
                return weight;
            }
        }

        String group = permService.getPrimaryGroup(player);
        return resolveGroupWeight(group);
    }

    private int resolveGroupWeight(String group) {
        if (group == null || group.isBlank()) {
            return 0;
        }
        return switch (group.toLowerCase()) {
            case "owner", "admin", "administrator" -> 900;
            case "manager", "headmod", "headadmin" -> 800;
            case "srmod", "seniormod", "seniormoderator" -> 700;
            case "mod", "moderator" -> 500;
            case "jrmod", "junior", "helper", "trainee", "trial" -> 300;
            case "vip", "mvp", "hero", "champion" -> 100;
            default -> 0;
        };
    }

    /**
     * Determines whether an actor has strictly higher authority than the target.
     *
     * @param actor      Command sender executing the action
     * @param targetUuid Target player UUID
     * @return true if actor authority > target authority
     */
    public boolean canPunish(CommandSender actor, UUID targetUuid) {
        if (actor instanceof ConsoleCommandSender) {
            return true;
        }
        if (targetUuid == null) {
            return true;
        }
        int actorAuth = getAuthority(actor);
        int targetAuth = getAuthority(targetUuid);
        return actorAuth > targetAuth;
    }
}
