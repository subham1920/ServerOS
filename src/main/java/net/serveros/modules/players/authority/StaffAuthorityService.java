package net.serveros.modules.players.authority;

import net.serveros.ServerOSPlugin;
import net.serveros.core.authority.AuthorityResolver;
import org.bukkit.command.CommandSender;

import java.util.Objects;
import java.util.UUID;

/**
 * Service managing staff authority hierarchy checks, delegating to the centralized {@link AuthorityResolver}.
 */
public class StaffAuthorityService implements AuthorityResolver {

    private final ServerOSPlugin plugin;

    public StaffAuthorityService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    @Override
    public int getAuthority(CommandSender sender) {
        AuthorityResolver resolver = plugin.getAuthorityResolver();
        if (resolver == null) {
            resolver = new net.serveros.core.authority.DefaultAuthorityResolver(plugin);
        }
        return resolver.getAuthority(sender);
    }

    @Override
    public int getAuthority(UUID playerUuid) {
        AuthorityResolver resolver = plugin.getAuthorityResolver();
        if (resolver == null) {
            resolver = new net.serveros.core.authority.DefaultAuthorityResolver(plugin);
        }
        return resolver.getAuthority(playerUuid);
    }

    /**
     * Determines whether an actor has strictly higher authority than the target.
     *
     * @param actor      Command sender executing the action
     * @param targetUuid Target player UUID
     * @return true if actor authority > target authority
     */
    public boolean canPunish(CommandSender actor, UUID targetUuid) {
        return hasAuthorityOver(actor, targetUuid);
    }
}
