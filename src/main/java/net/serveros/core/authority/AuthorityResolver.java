package net.serveros.core.authority;

import org.bukkit.command.CommandSender;

import java.util.UUID;

/**
 * Core contract for resolving staff and administrative authority across ServerOS modules.
 * Ensures consistent hierarchy enforcement independent of which specific modules are enabled.
 */
public interface AuthorityResolver {

    /**
     * Resolves the numeric authority score for an active CommandSender.
     * Precedence: Console (Integer.MAX_VALUE) > OP (1000) > max(serveros.authority.<N>) > RankService Weight > 0.
     *
     * @param sender Command sender to evaluate
     * @return Calculated authority score
     */
    int getAuthority(CommandSender sender);

    /**
     * Resolves the numeric authority score for a player UUID (online or offline).
     *
     * @param playerUuid Player UUID to evaluate
     * @return Calculated authority score
     */
    int getAuthority(UUID playerUuid);

    /**
     * Evaluates if an actor has strictly higher authority than a target player.
     *
     * @param actor       Command sender executing the action
     * @param targetPlayer Target player UUID
     * @return true if actor authority > target authority
     */
    default boolean hasAuthorityOver(CommandSender actor, UUID targetPlayer) {
        if (actor == null || targetPlayer == null) return false;
        return getAuthority(actor) > getAuthority(targetPlayer);
    }

    /**
     * Evaluates if an actor has strictly higher authority than a target rank/numeric weight.
     *
     * @param actor        Command sender executing the action
     * @param targetWeight Numeric target weight
     * @return true if actor authority > targetWeight
     */
    default boolean hasAuthorityOver(CommandSender actor, int targetWeight) {
        if (actor == null) return false;
        return getAuthority(actor) > targetWeight;
    }

    /**
     * Evaluates if a sender meets or exceeds a minimum required authority threshold.
     *
     * @param sender           Command sender to evaluate
     * @param minimumAuthority Minimum required authority
     * @return true if sender authority >= minimumAuthority
     */
    default boolean hasAuthority(CommandSender sender, int minimumAuthority) {
        if (sender == null) return false;
        return getAuthority(sender) >= minimumAuthority;
    }
}
