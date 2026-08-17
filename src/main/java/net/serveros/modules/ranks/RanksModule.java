package net.serveros.modules.ranks;

import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.serveros.ServerOSPlugin;
import net.serveros.api.module.AbstractModule;
import net.serveros.api.module.ModuleMetadata;
import net.serveros.core.permission.PermissionProvider;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.ranks.command.*;
import net.serveros.modules.ranks.listener.LuckPermsEventListener;
import net.serveros.modules.ranks.listener.RankPlayerListener;
import net.serveros.modules.ranks.provider.InternalRankProvider;
import net.serveros.modules.ranks.provider.LuckPermsRankProvider;
import net.serveros.modules.ranks.provider.RankProvider;
import net.serveros.modules.ranks.service.*;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

/**
 * ServerOS Ranks & Permissions Module (Phase 7).
 * Provides unified, GUI-first rank and permission management bridging native ServerOS ranks with LuckPerms 5.5.
 */
public class RanksModule extends AbstractModule {

    private RankService rankService;
    private RankAuthorizationService authorizationService;
    private RankAuditService auditService;
    private RankExpirationService expirationService;
    private UserPermissionService userPermissionService;
    private LuckPermsEventListener luckPermsEventListener;

    public RanksModule(ServerOSPlugin plugin) {
        super(plugin, new ModuleMetadata(
                "ranks",
                "Ranks & Permissions",
                "GUI-first rank and permission management platform",
                "1.0.0",
                List.of(),
                List.of("player-management")
        ));
    }

    @Override
    public void onEnable() {
        StaffAuthorityService authorityService = null;
        var optPlayers = getPlugin().getModuleManager().getModule("player-management");
        if (optPlayers.isPresent() && optPlayers.get() instanceof PlayerManagementModule playersModule) {
            authorityService = playersModule.getAuthorityService();
        }

        this.authorizationService = new RankAuthorizationService(getPlugin(), authorityService);
        this.auditService = new RankAuditService(getPlugin());
        this.expirationService = new RankExpirationService(getPlugin());
        this.userPermissionService = new UserPermissionService(getPlugin());

        RankInheritanceEngine inheritanceEngine = new RankInheritanceEngine();
        InternalPermissionEngine permissionEngine = new InternalPermissionEngine(inheritanceEngine);

        RankProvider provider;
        if (getPlugin().getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            try {
                LuckPerms lp = LuckPermsProvider.get();
                provider = new LuckPermsRankProvider(getPlugin(), lp, auditService);
                this.luckPermsEventListener = new LuckPermsEventListener(lp, null);
                getLogger().info("RanksModule: Bound to LuckPerms 5.5 authoritative provider.");
            } catch (Throwable t) {
                getLogger().warn("LuckPerms detected but failed to bind provider. Falling back to Internal: " + t.getMessage());
                InternalRankProvider internal = new InternalRankProvider(getPlugin(), permissionEngine, inheritanceEngine, expirationService, auditService, userPermissionService);
                internal.init();
                provider = internal;
            }
        } else {
            InternalRankProvider internal = new InternalRankProvider(getPlugin(), permissionEngine, inheritanceEngine, expirationService, auditService, userPermissionService);
            internal.init();
            provider = internal;
            getLogger().info("RanksModule: Initialized Internal standalone rank provider.");
        }

        this.rankService = new RankService(getPlugin(), authorizationService, provider);

        if (luckPermsEventListener != null) {
            luckPermsEventListener = new LuckPermsEventListener(LuckPermsProvider.get(), rankService);
            luckPermsEventListener.register();
        }

        // Bridge Core PermissionService to use RankService provider
        getPlugin().getPermissionService().setProvider(new PermissionProvider() {
            @Override
            public boolean hasPermission(CommandSender sender, String permission) {
                return rankService.hasPermission(sender, permission);
            }

            @Override
            public String getPrimaryGroup(Player player) {
                if (player == null) return "default";
                try {
                    return rankService.getPlayerEffectiveRank(player.getUniqueId()).join().primaryGroupId();
                } catch (Exception e) {
                    return "default";
                }
            }

            @Override
            public String getPrefix(Player player) {
                if (player == null) return "";
                try {
                    return rankService.getPlayerEffectiveRank(player.getUniqueId()).join().prefix();
                } catch (Exception e) {
                    return "";
                }
            }

            @Override
            public String getSuffix(Player player) {
                if (player == null) return "";
                try {
                    return rankService.getPlayerEffectiveRank(player.getUniqueId()).join().suffix();
                } catch (Exception e) {
                    return "";
                }
            }

            @Override
            public String getName() {
                return rankService.getProviderName();
            }
        });

        // Register Listeners
        registerListener(new RankPlayerListener(rankService));

        // Register Commands
        getPlugin().getCommandService().registerCommand(new RanksCommand(getPlugin(), rankService));
        getPlugin().getCommandService().registerCommand(new RankCommand(getPlugin(), rankService));
        getPlugin().getCommandService().registerCommand(new SetRankCommand(getPlugin(), rankService));
        getPlugin().getCommandService().registerCommand(new DelRankCommand(getPlugin(), rankService));
        getPlugin().getCommandService().registerCommand(new RankInfoCommand(getPlugin(), rankService));
        getPlugin().getCommandService().registerCommand(new PermissionCommand(getPlugin(), rankService));

        getLogger().info("RanksModule enabled successfully.");
    }

    @Override
    public void onDisable() {
        if (luckPermsEventListener != null) {
            luckPermsEventListener.unregister();
        }
        if (expirationService != null) {
            expirationService.shutdown();
        }
        if (auditService != null) {
            auditService.shutdown();
        }
        if (userPermissionService != null) {
            userPermissionService.shutdown();
        }
        if (rankService != null) {
            rankService.shutdown();
        }
        getLogger().info("RanksModule disabled.");
    }

    public RankService getRankService() {
        return rankService;
    }

    public RankAuthorizationService getAuthorizationService() {
        return authorizationService;
    }

    public RankAuditService getAuditService() {
        return auditService;
    }

    public RankExpirationService getExpirationService() {
        return expirationService;
    }

    public UserPermissionService getUserPermissionService() {
        return userPermissionService;
    }
}
