package net.serveros.modules.ranks.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.authority.AuthorityResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;

/**
 * Centralized authorization validator enforcing rank hierarchy boundaries across commands and GUIs.
 */
public class RankAuthorizationService {

    private final ServerOSPlugin plugin;
    private final AuthorityResolver authorityResolver;

    public RankAuthorizationService(ServerOSPlugin plugin, AuthorityResolver authorityResolver) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.authorityResolver = authorityResolver != null ? authorityResolver : plugin.getAuthorityResolver();
    }

    public int getActorAuthority(CommandSender sender) {
        if (sender == null) return 0;
        if (sender instanceof ConsoleCommandSender) return Integer.MAX_VALUE;
        if (sender instanceof Player p && p.hasPermission("serveros.ranks.bypass-hierarchy")) return Integer.MAX_VALUE;
        AuthorityResolver res = (authorityResolver != null) ? authorityResolver : plugin.getAuthorityResolver();
        return res != null ? res.getAuthority(sender) : 0;
    }

    public int getTargetAuthority(UUID targetUuid) {
        if (targetUuid == null) return 0;
        AuthorityResolver res = (authorityResolver != null) ? authorityResolver : plugin.getAuthorityResolver();
        return res != null ? res.getAuthority(targetUuid) : 0;
    }

    public boolean canCreateRank(CommandSender actor, int rankWeight) {
        return getActorAuthority(actor) > rankWeight;
    }

    public boolean canEditRank(CommandSender actor, int targetRankWeight) {
        return getActorAuthority(actor) > targetRankWeight;
    }

    public boolean canDeleteRank(CommandSender actor, int targetRankWeight) {
        return getActorAuthority(actor) > targetRankWeight;
    }

    public boolean canAssignRank(CommandSender actor, UUID targetPlayer, int rankWeight) {
        int actorAuth = getActorAuthority(actor);
        int targetAuth = getTargetAuthority(targetPlayer);
        return actorAuth > targetAuth && actorAuth > rankWeight;
    }

    public boolean canRemoveRank(CommandSender actor, UUID targetPlayer, int rankWeight) {
        int actorAuth = getActorAuthority(actor);
        int targetAuth = getTargetAuthority(targetPlayer);
        return actorAuth > targetAuth && actorAuth > rankWeight;
    }

    public boolean canEditPermissions(CommandSender actor, int rankWeight) {
        return getActorAuthority(actor) > rankWeight;
    }

    public boolean canEditUserPermissions(CommandSender actor, UUID targetPlayer) {
        return getActorAuthority(actor) > getTargetAuthority(targetPlayer);
    }
}
