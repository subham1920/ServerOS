package net.serveros.modules.tablist.service;

import net.kyori.adventure.text.Component;
import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.model.TablistConfig;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Master coordinator for the Tablist module, managing player rendering,
 * native list ordering, dynamic header/footers, and cache invalidation.
 */
public class TablistService {

    private final ServerOSPlugin plugin;
    private final TablistPlatformAdapter adapter;
    private final RankService rankService;
    private final VanishService vanishService;
    private final HeaderFooterRenderer headerFooterRenderer;
    private final PlayerListRenderer playerListRenderer;
    private final TabAnimationService animationService;
    private final ServerOSLogger logger = new ServerOSLogger("Tablist");

    private TablistConfig config;
    private volatile String cachedTps = "20.00";

    private final Map<UUID, Component> renderedNameCache = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> renderedOrderCache = new ConcurrentHashMap<>();

    public TablistService(
            ServerOSPlugin plugin,
            TablistPlatformAdapter adapter,
            RankService rankService,
            VanishService vanishService,
            TablistConfig initialConfig
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.adapter = Objects.requireNonNull(adapter, "adapter cannot be null");
        this.rankService = rankService;
        this.vanishService = vanishService;
        this.config = initialConfig != null ? initialConfig : TablistConfig.defaultDefaults();

        this.headerFooterRenderer = new HeaderFooterRenderer(plugin, adapter, vanishService);
        this.playerListRenderer = new PlayerListRenderer(plugin, adapter, rankService, vanishService);
        this.animationService = new TabAnimationService();
    }

    public TablistConfig getConfig() {
        return config;
    }

    public void setConfig(TablistConfig config) {
        this.config = Objects.requireNonNull(config, "config cannot be null");
        animationService.reset();
        invalidateAll();
        updateAll();
        logger.info("Tablist configuration reloaded.");
    }

    /**
     * Updates the formatted tablist name, list order, and header/footer for a specific player.
     */
    public void updatePlayer(Player player) {
        if (player == null || !player.isOnline() || !config.enabled()) {
            return;
        }

        // 1. Update Player List Name
        Component renderedName = playerListRenderer.renderPlayerListName(player, config);
        renderedNameCache.put(player.getUniqueId(), renderedName);
        adapter.setPlayerListName(player, renderedName);

        // 2. Update Player List Order (if sorting enabled)
        if (config.sortingEnabled()) {
            int rankWeight = resolveRankWeight(player);
            boolean isStaff = player.hasPermission("serveros.staff.mode") || rankWeight >= 500;
            int order = TablistOrderCalculator.calculateOrder(config.sortMode(), rankWeight, isStaff, player.getName());
            renderedOrderCache.put(player.getUniqueId(), order);
            adapter.setPlayerListOrder(player, order);
        }

        // 3. Update Header and Footer
        updateHeaderFooter(player);
    }

    /**
     * Updates header and footer for a single viewer.
     */
    public void updateHeaderFooter(Player player) {
        if (player == null || !player.isOnline() || !config.enabled()) {
            return;
        }

        Component header = Component.empty();
        if (config.headerEnabled()) {
            List<String> lines = animationService.getCurrentHeaderLines(config);
            header = headerFooterRenderer.renderLines(player, lines, cachedTps);
        }

        Component footer = Component.empty();
        if (config.footerEnabled()) {
            List<String> lines = animationService.getCurrentFooterLines(config);
            footer = headerFooterRenderer.renderLines(player, lines, cachedTps);
        }

        adapter.sendHeaderAndFooter(player, header, footer);
    }

    /**
     * Refreshes all currently online players.
     */
    public void updateAll() {
        if (plugin.getServer() == null) return;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            updatePlayer(player);
        }
    }

    /**
     * Refreshes only header and footer components for all online players (used during animation ticks).
     */
    public void updateAllHeaderFooter() {
        if (plugin.getServer() == null) return;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            updateHeaderFooter(player);
        }
    }

    /**
     * Ticks animation frames if enabled.
     */
    public void tickAnimation() {
        if (config.enabled() && config.animationEnabled()) {
            animationService.tick(config);
            updateAllHeaderFooter();
        }
    }

    /**
     * Updates the cached server TPS value.
     */
    public void updateTps(double tps) {
        double clamped = Math.clamp(tps, 0.0, 20.0);
        this.cachedTps = String.format(Locale.ROOT, "%.2f", clamped);
    }

    public String getCachedTps() {
        return cachedTps;
    }

    public void invalidatePlayer(UUID uuid) {
        if (uuid != null) {
            renderedNameCache.remove(uuid);
            renderedOrderCache.remove(uuid);
        }
    }

    public void invalidateAll() {
        renderedNameCache.clear();
        renderedOrderCache.clear();
    }

    public int resolveRankWeight(Player player) {
        if (rankService != null) {
            try {
                EffectiveRank rank = rankService.getCachedPlayerEffectiveRank(player.getUniqueId());
                if (rank != null && !rank.primaryGroupId().equals("default")) return rank.weight();

                CompletableFuture<EffectiveRank> future = rankService.getPlayerEffectiveRank(player.getUniqueId());
                if (future != null && future.isDone() && !future.isCompletedExceptionally()) {
                    EffectiveRank fRank = future.getNow(null);
                    if (fRank != null) return fRank.weight();
                }
                if (rank != null) return rank.weight();
            } catch (Exception ignored) {}
        }
        return player.isOp() ? 1000 : 0;
    }

    public HeaderFooterRenderer getHeaderFooterRenderer() {
        return headerFooterRenderer;
    }

    public PlayerListRenderer getPlayerListRenderer() {
        return playerListRenderer;
    }

    public TabAnimationService getAnimationService() {
        return animationService;
    }

    public TablistPlatformAdapter getAdapter() {
        return adapter;
    }
}
