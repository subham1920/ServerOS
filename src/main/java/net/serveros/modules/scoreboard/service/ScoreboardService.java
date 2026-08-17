package net.serveros.modules.scoreboard.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.*;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central coordinator for the Scoreboard module managing player sessions,
 * template resolution, differential rendering, animations, and periodic updates.
 */
public class ScoreboardService {

    private final ServerOSPlugin plugin;
    private final ScoreboardPlatformAdapter adapter;
    private final RankService rankService;
    private final VanishService vanishService;
    private final StaffModeService staffModeService;
    private final ScoreboardPreferenceService preferenceService;
    private final TemplateSelectionService templateSelectionService;
    private final ScoreboardLineRenderer lineRenderer;
    private final ScoreboardAnimationService animationService;
    private final ScoreboardSessionManager sessionManager;
    private final ServerOSLogger logger = new ServerOSLogger("Scoreboard");

    private ScoreboardConfig config;
    private volatile String cachedTps = "20.00";
    private volatile String cachedMspt = "0.0";
    private volatile int cachedOnlineCount = 0;
    private volatile int cachedVanishedCount = 0;
    private final ConcurrentHashMap<UUID, String> balanceCache = new ConcurrentHashMap<>();

    public ScoreboardService(
            ServerOSPlugin plugin,
            ScoreboardPlatformAdapter adapter,
            RankService rankService,
            VanishService vanishService,
            StaffModeService staffModeService,
            ScoreboardPreferenceService preferenceService,
            ScoreboardConfig initialConfig
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.adapter = Objects.requireNonNull(adapter, "adapter cannot be null");
        this.rankService = rankService;
        this.vanishService = vanishService;
        this.staffModeService = staffModeService;
        this.preferenceService = Objects.requireNonNull(preferenceService, "preferenceService cannot be null");
        this.config = initialConfig != null ? initialConfig : ScoreboardConfig.defaultDefaults();

        this.templateSelectionService = new TemplateSelectionService();
        this.lineRenderer = new ScoreboardLineRenderer(plugin, adapter, rankService, vanishService, staffModeService);
        this.animationService = new ScoreboardAnimationService();
        this.sessionManager = new ScoreboardSessionManager(adapter);
    }

    public ScoreboardConfig getConfig() {
        return config;
    }

    public void setConfig(ScoreboardConfig config) {
        this.config = Objects.requireNonNull(config, "config cannot be null");
        updateAll(true);
        logger.info("Scoreboard configuration reloaded.");
    }

    /**
     * Updates and renders the scoreboard for a specific player.
     */
    public void updatePlayer(Player player, boolean force) {
        if (player == null || !player.isOnline()) return;

        if (!config.enabled() || config.ownershipMode() == ScoreboardOwnershipMode.DISABLED) {
            sessionManager.releaseSession(player, config.restorePrevious());
            return;
        }

        boolean playerEnabled = preferenceService.isScoreboardEnabled(player.getUniqueId());
        if (!playerEnabled) {
            sessionManager.releaseSession(player, config.restorePrevious());
            return;
        }

        // Check external takeover
        sessionManager.checkExternalTakeover(player, config.takeoverPolicy());

        ScoreboardTemplate template = templateSelectionService.selectTemplate(player, config);
        ScoreboardSession session = sessionManager.getSession(player.getUniqueId());

        if (session == null || session.getState() != ScoreboardOwnershipState.ACTIVE) {
            session = sessionManager.acquireSession(player, template.id());
        }

        if (session == null) return;

        // If active template changed, update session template
        if (!Objects.equals(session.getActiveTemplateId(), template.id())) {
            session.setActiveTemplateId(template.id());
            session.setTitleFrameIndex(0);
            session.clearLines();
            force = true;
        }

        String currentTitle = animationService.getCurrentTitleFrame(session, template);
        int visibleCount = calculateVisiblePlayerCount(player);
        String balance = balanceCache.getOrDefault(player.getUniqueId(), "0.00");

        lineRenderer.renderAndApply(
                player,
                session,
                template,
                currentTitle,
                cachedTps,
                cachedMspt,
                visibleCount,
                balance,
                force
        );
    }

    /**
     * Refreshes all online player scoreboards.
     */
    public void updateAll(boolean force) {
        if (plugin.getServer() == null) return;
        updateCounts();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            updatePlayer(player, force);
        }
    }

    /**
     * Dynamic tick: updates TPS, in-game time, vitals, and coordinates.
     */
    public void tickDynamic() {
        if (plugin.getServer() == null) return;
        updateTps();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            updatePlayer(player, false);
        }
    }

    /**
     * Ping & player count tick: updates network ping and online counts.
     */
    public void tickPingAndCounts() {
        if (plugin.getServer() == null) return;
        updateCounts();
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            updatePlayer(player, false);
        }
    }

    /**
     * Animation tick: advances title frames for animated templates.
     */
    public void tickAnimation() {
        if (plugin.getServer() == null) return;
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            ScoreboardSession session = sessionManager.getSession(player.getUniqueId());
            if (session == null || session.getState() != ScoreboardOwnershipState.ACTIVE) continue;

            ScoreboardTemplate template = config.templates().get(session.getActiveTemplateId());
            if (template == null || template.titleFrames().size() <= 1) continue;

            animationService.tick(session, template);
            updatePlayer(player, false);
        }
    }

    /**
     * Balance tick: queries Vault balances asynchronously and updates local cache.
     */
    public void tickBalances() {
        if (plugin.getServer() == null || plugin.getIntegrationService() == null) return;
        var vault = plugin.getIntegrationService().getVault();
        if (vault == null || !vault.hasEconomy()) return;

        for (Player player : plugin.getServer().getOnlinePlayers()) {
            try {
                double bal = vault.getEconomy().getBalance(player);
                balanceCache.put(player.getUniqueId(), String.format(Locale.ROOT, "%.2f", bal));
            } catch (Throwable ignored) {}
        }
    }

    public void toggleScoreboard(Player player) {
        if (player == null) return;
        UUID uuid = player.getUniqueId();
        boolean current = preferenceService.isScoreboardEnabled(uuid);
        boolean updated = !current;
        preferenceService.setScoreboardEnabled(uuid, updated);

        if (updated) {
            updatePlayer(player, true);
        } else {
            sessionManager.releaseSession(player, config.restorePrevious());
        }
    }

    public void onPlayerJoin(Player player) {
        updateCounts();
        preferenceService.loadPreferences(player.getUniqueId()).thenAcceptAsync(pref -> {
            if (player.isOnline()) {
                updatePlayer(player, true);
            }
        }, r -> plugin.getServer().getScheduler().runTask(plugin, r));
    }

    public void onPlayerQuit(Player player) {
        sessionManager.releaseSession(player, config.restorePrevious());
        preferenceService.evict(player.getUniqueId());
        balanceCache.remove(player.getUniqueId());
        updateCounts();
    }

    public void onWorldChange(Player player) {
        updatePlayer(player, true);
    }

    public void updateTps() {
        if (plugin.getServer() != null) {
            double[] tps = plugin.getServer().getTPS();
            if (tps != null && tps.length > 0) {
                double clamped = Math.clamp(tps[0], 0.0, 20.0);
                this.cachedTps = String.format(Locale.ROOT, "%.2f", clamped);
            }
            try {
                double mspt = plugin.getServer().getAverageTickTime();
                this.cachedMspt = String.format(Locale.ROOT, "%.1f", mspt);
            } catch (Throwable ignored) {}
        }
    }

    public void updateCounts() {
        if (plugin.getServer() == null) return;
        this.cachedOnlineCount = plugin.getServer().getOnlinePlayers().size();
        if (vanishService != null) {
            this.cachedVanishedCount = vanishService.getVanishedPlayers().size();
        } else {
            this.cachedVanishedCount = 0;
        }
    }

    private int calculateVisiblePlayerCount(Player viewer) {
        if (vanishService == null || plugin.getServer() == null) {
            return cachedOnlineCount;
        }
        if (viewer.hasPermission("serveros.staff.vanish.see")) {
            return cachedOnlineCount;
        }
        return Math.max(1, cachedOnlineCount - cachedVanishedCount);
    }

    public String getCachedTps() {
        return cachedTps;
    }

    public String getCachedMspt() {
        return cachedMspt;
    }

    public ScoreboardSessionManager getSessionManager() {
        return sessionManager;
    }

    public ScoreboardPreferenceService getPreferenceService() {
        return preferenceService;
    }

    public TemplateSelectionService getTemplateSelectionService() {
        return templateSelectionService;
    }

    public ScoreboardPlatformAdapter getAdapter() {
        return adapter;
    }
}
