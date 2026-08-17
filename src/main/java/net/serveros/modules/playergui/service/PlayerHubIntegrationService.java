package net.serveros.modules.playergui.service;

import net.serveros.ServerOSPlugin;
import net.serveros.api.module.ModuleState;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.homes.HomesModule;
import net.serveros.modules.players.PlayerManagementModule;
import net.serveros.modules.ranks.RanksModule;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.spawn.SpawnModule;
import net.serveros.modules.tpa.TpaModule;
import net.serveros.modules.warps.WarpsModule;
import org.bukkit.Statistic;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Service orchestrating graceful, null-safe integrations with optional ServerOS feature modules.
 * <p>
 * CRITICAL ARCHITECTURAL BOUNDARY:
 * This service strictly exposes self-facing player data and navigation routes.
 * It NEVER exposes administrative player management, staff hierarchy, punishments, or offline edits.
 */
public class PlayerHubIntegrationService {

    private final ServerOSPlugin plugin;

    public PlayerHubIntegrationService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    /**
     * Checks whether a feature module is currently registered and actively enabled.
     *
     * @param moduleId Module identifier (e.g. "homes", "warps", "spawn", "tpa", "chat", "ranks", "scoreboard")
     * @return true if enabled
     */
    public boolean isModuleEnabled(String moduleId) {
        if (plugin.getModuleManager() == null) {
            return false;
        }
        return plugin.getModuleManager().getModule(moduleId)
                .map(m -> m.getState() == ModuleState.ENABLED)
                .orElse(false);
    }

    // --- Homes Integration ---

    public int getHomesCount(Player player) {
        if (!isModuleEnabled("homes")) return 0;
        return plugin.getModuleManager().getModule("homes")
                .filter(m -> m instanceof HomesModule)
                .map(m -> {
                    try {
                        return ((HomesModule) m).getHomeService().getHomes(player.getUniqueId()).join().size();
                    } catch (Exception e) {
                        return 0;
                    }
                })
                .orElse(0);
    }

    public int getHomesLimit(Player player) {
        if (!isModuleEnabled("homes")) return 0;
        return plugin.getModuleManager().getModule("homes")
                .filter(m -> m instanceof HomesModule)
                .map(m -> ((HomesModule) m).getHomeService().getMaxHomes(player))
                .orElse(0);
    }

    public void openHomesGui(Player player) {
        if (!isModuleEnabled("homes")) return;
        plugin.getModuleManager().getModule("homes")
                .filter(m -> m instanceof HomesModule)
                .ifPresent(m -> ((HomesModule) m).getHomesGui().open(player, player.getUniqueId(), 0));
    }

    // --- Warps Integration ---

    public int getAccessibleWarpsCount(Player player) {
        if (!isModuleEnabled("warps")) return 0;
        return plugin.getModuleManager().getModule("warps")
                .filter(m -> m instanceof WarpsModule)
                .map(m -> ((WarpsModule) m).getWarpService().getAccessibleWarps(player).size())
                .orElse(0);
    }

    // --- Spawn Integration ---

    public void teleportToSpawn(Player player) {
        if (!isModuleEnabled("spawn")) return;
        plugin.getModuleManager().getModule("spawn")
                .filter(m -> m instanceof SpawnModule)
                .ifPresent(m -> {
                    SpawnModule spawnMod = (SpawnModule) m;
                    var resolved = spawnMod.getSpawnService().resolveSpawn(player, null, false);
                    if (resolved.location() != null) {
                        spawnMod.getTeleportService().startTeleport(
                                player,
                                resolved.location(),
                                resolved.type(),
                                resolved.spawnPoint() != null ? resolved.spawnPoint().id() : "Spawn"
                        );
                    }
                });
    }

    public Optional<String> getSpawnWorldName(Player player) {
        if (!isModuleEnabled("spawn")) return Optional.empty();
        return plugin.getModuleManager().getModule("spawn")
                .filter(m -> m instanceof SpawnModule)
                .flatMap(m -> {
                    var target = ((SpawnModule) m).getSpawnService().resolveSpawn(player, null, false);
                    if (target.spawnPoint() != null) {
                        return Optional.of(target.spawnPoint().worldUuid().toString());
                    }
                    return Optional.empty();
                });
    }

    // --- TPA Integration ---

    public int getPendingIncomingTpaCount(Player player) {
        if (!isModuleEnabled("tpa")) return 0;
        return plugin.getModuleManager().getModule("tpa")
                .filter(m -> m instanceof TpaModule)
                .map(m -> ((TpaModule) m).getTpaService().getIncomingRequests(player.getUniqueId()).size())
                .orElse(0);
    }

    public int getPendingOutgoingTpaCount(Player player) {
        if (!isModuleEnabled("tpa")) return 0;
        return plugin.getModuleManager().getModule("tpa")
                .filter(m -> m instanceof TpaModule)
                .map(m -> ((TpaModule) m).getTpaService().getOutgoingRequests(player.getUniqueId()).size())
                .orElse(0);
    }

    // --- Ranks Integration ---

    public CompletableFuture<EffectiveRank> getEffectiveRank(Player player) {
        if (!isModuleEnabled("ranks")) {
            return CompletableFuture.completedFuture(
                    new EffectiveRank("Internal", "default", "Default", 0, "", "", Collections.emptyMap(), false, 0)
            );
        }

        return plugin.getModuleManager().getModule("ranks")
                .filter(m -> m instanceof RanksModule)
                .map(m -> ((RanksModule) m).getRankService().getPlayerEffectiveRank(player.getUniqueId()))
                .orElseGet(() -> CompletableFuture.completedFuture(
                        new EffectiveRank("Internal", "default", "Default", 0, "", "", Collections.emptyMap(), false, 0)
                ));
    }

    // --- Player Profile & Statistics Integration (Self-Facing Only) ---

    public String getFormattedPlaytime(Player player) {
        if (isModuleEnabled("player-management")) {
            var optPlayerMod = plugin.getModuleManager().getModule("player-management");
            if (optPlayerMod.isPresent() && optPlayerMod.get() instanceof PlayerManagementModule playerMod) {
                var optProfile = playerMod.getProfileService().getCachedProfile(player.getUniqueId());
                if (optProfile.isPresent()) {
                    long totalMillis = optProfile.get().playTimeMillis();
                    return TextUtils.formatDuration((int) (totalMillis / 1000L));
                }
            }
        }

        // Vanilla stats fallback
        try {
            int ticks = player.getStatistic(Statistic.PLAY_ONE_MINUTE);
            int seconds = ticks / 20;
            return TextUtils.formatDuration(seconds);
        } catch (Throwable ignored) {
            return "0s";
        }
    }

    public Optional<Double> getVaultBalance(Player player) {
        if (plugin.getIntegrationService() != null && plugin.getIntegrationService().getVault() != null) {
            var vault = plugin.getIntegrationService().getVault();
            if (vault.isHooked() && vault.hasEconomy()) {
                try {
                    return Optional.of(vault.getEconomy().getBalance(player));
                } catch (Throwable ignored) {
                    return Optional.empty();
                }
            }
        }
        return Optional.empty();
    }
}
