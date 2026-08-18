package net.serveros.modules.scoreboard.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.scoreboard.adapter.ScoreboardPlatformAdapter;
import net.serveros.modules.scoreboard.model.ScoreboardSession;
import net.serveros.modules.scoreboard.model.ScoreboardTemplate;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * High-performance line renderer evaluating MiniMessage templates and placeholders,
 * performing component diffing for flicker-free in-place score updates.
 */
public class ScoreboardLineRenderer {

    private final ServerOSPlugin plugin;
    private final ScoreboardPlatformAdapter adapter;
    private final RankService rankService;
    private final VanishService vanishService;
    private final StaffModeService staffModeService;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private final DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ROOT);

    public ScoreboardLineRenderer(
            ServerOSPlugin plugin,
            ScoreboardPlatformAdapter adapter,
            RankService rankService,
            VanishService vanishService,
            StaffModeService staffModeService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.adapter = Objects.requireNonNull(adapter, "adapter cannot be null");
        this.rankService = rankService;
        this.vanishService = vanishService;
        this.staffModeService = staffModeService;
    }

    /**
     * Renders and applies the complete template to a player's active scoreboard session.
     * Skips individual lines if the rendered Component has not changed (differential update).
     */
    public void renderAndApply(
            Player viewer,
            ScoreboardSession session,
            ScoreboardTemplate template,
            String currentTitleFrame,
            String cachedTps,
            String cachedMspt,
            int visibleCount,
            String cachedBalance,
            boolean force
    ) {
        if (viewer == null || !viewer.isOnline() || session == null || template == null) {
            return;
        }
        if (session.getSidebarObjective() == null) {
            return;
        }

        TagResolver resolver = createViewerResolver(viewer, cachedTps, cachedMspt, visibleCount, cachedBalance);

        // 1. Render and apply Title
        Component newTitle = miniMessage.deserialize(currentTitleFrame != null ? currentTitleFrame : "<bold>ServerOS</bold>", resolver);
        if (force || !Objects.equals(newTitle, session.getCurrentTitle())) {
            session.setCurrentTitle(newTitle);
            adapter.setObjectiveTitle(session.getSidebarObjective(), newTitle);
        }

        // 2. Render and apply Lines
        List<String> rawLines = template.lines();
        int lineCount = Math.min(ScoreboardSession.MAX_LINES, rawLines.size());

        for (int i = 0; i < lineCount; i++) {
            String rawLine = rawLines.get(i);
            Component newLine = rawLine != null && !rawLine.isEmpty()
                    ? miniMessage.deserialize(rawLine, resolver)
                    : Component.empty();

            int scoreValue = ScoreboardSession.MAX_LINES - i;
            Component currentLine = session.getLine(i);

            if (force || !Objects.equals(newLine, currentLine)) {
                session.setLine(i, newLine);
                adapter.setScoreLine(session.getSidebarObjective(), i, scoreValue, newLine);
            }
        }

        // 3. Clear/evict remaining unused score lines if template shrunk
        for (int i = lineCount; i < ScoreboardSession.MAX_LINES; i++) {
            if (session.getLine(i) != null) {
                session.setLine(i, null);
                adapter.resetScoreLine(session.getSidebarObjective(), i);
            }
        }

        session.setLastRenderTimestamp(System.currentTimeMillis());
    }

    /**
     * Builds comprehensive TagResolver with viewer-specific and server placeholders.
     */
    public TagResolver createViewerResolver(
            Player viewer,
            String cachedTps,
            String cachedMspt,
            int visibleCount,
            String cachedBalance
    ) {
        int totalOnline = (plugin.getServer() != null) ? plugin.getServer().getOnlinePlayers().size() : 0;
        int maxPlayers = (plugin.getServer() != null) ? plugin.getServer().getMaxPlayers() : 0;
        int ping = viewer.getPing();

        double health = viewer.getHealth();
        double maxHealth = 20.0;
        try {
            AttributeInstance attr = viewer.getAttribute(Attribute.MAX_HEALTH);
            if (attr != null) maxHealth = attr.getValue();
        } catch (Throwable ignored) {}

        int hunger = viewer.getFoodLevel();
        int blockX = (viewer.getLocation() != null) ? viewer.getLocation().getBlockX() : 0;
        int blockY = (viewer.getLocation() != null) ? viewer.getLocation().getBlockY() : 0;
        int blockZ = (viewer.getLocation() != null) ? viewer.getLocation().getBlockZ() : 0;

        String viewerName = (viewer.getName() != null) ? viewer.getName() : "Player";
        String worldName = (viewer.getWorld() != null && viewer.getWorld().getName() != null) ? viewer.getWorld().getName() : "world";
        EffectiveRank rank = resolveEffectiveRank(viewer);
        String rankDisplay = (rank != null && rank.displayName() != null) ? rank.displayName() : "Player";
        String rankPrefix = (rank != null && rank.prefix() != null) ? rank.prefix() : "";
        String rankSuffix = (rank != null && rank.suffix() != null) ? rank.suffix() : "";
        int rankWeight = (rank != null) ? rank.weight() : 0;

        boolean isStaff = viewer.hasPermission("serveros.staff.mode") || rankWeight >= 500
                || (staffModeService != null && staffModeService.isInStaffMode(viewer.getUniqueId()));

        boolean isVanished = (vanishService != null) && vanishService.isVanished(viewer);
        boolean canSeeVanished = (vanishService != null) && vanishService.canSeeVanished(viewer, 1000);

        String staffBadge = isStaff ? "<red>[STAFF]</red>" : "";
        String vanishedBadge = (isVanished && canSeeVanished) ? "<gray>[V]</gray>" : "";

        // Calculate in-game time (HH:mm)
        long worldTime = (viewer.getWorld() != null) ? viewer.getWorld().getTime() : 0;
        long hours = ((worldTime / 1000) + 6) % 24;
        long minutes = (worldTime % 1000) * 60 / 1000;
        String inGameTime = String.format(Locale.ROOT, "%02d:%02d", hours, minutes);
        String dateStr = LocalDate.now().format(dateFormatter);

        PlaceholderRegistry registry = plugin.getMessageService().getPlaceholderRegistry();

        return registry.buildResolver(
                Placeholder.parsed("player", viewerName),
                Placeholder.parsed("display_name", viewerName),
                Placeholder.parsed("rank", rankDisplay),
                Placeholder.parsed("rank_prefix", rankPrefix),
                Placeholder.parsed("rank_suffix", rankSuffix),
                Placeholder.parsed("rank_weight", String.valueOf(rankWeight)),
                Placeholder.parsed("ping", String.valueOf(ping)),
                Placeholder.parsed("health", String.format(Locale.ROOT, "%.1f", health)),
                Placeholder.parsed("max_health", String.format(Locale.ROOT, "%.0f", maxHealth)),
                Placeholder.parsed("hunger", String.valueOf(hunger)),
                Placeholder.parsed("world", worldName),
                Placeholder.parsed("world_name", worldName),
                Placeholder.parsed("x", String.valueOf(blockX)),
                Placeholder.parsed("y", String.valueOf(blockY)),
                Placeholder.parsed("z", String.valueOf(blockZ)),
                Placeholder.parsed("balance", cachedBalance != null ? cachedBalance : "0.00"),
                Placeholder.parsed("staff", staffBadge),
                Placeholder.parsed("vanished", vanishedBadge),
                Placeholder.parsed("online_players", String.valueOf(totalOnline)),
                Placeholder.parsed("visible_players", String.valueOf(visibleCount)),
                Placeholder.parsed("max_players", String.valueOf(maxPlayers)),
                Placeholder.parsed("server_tps", cachedTps != null ? cachedTps : "20.00"),
                Placeholder.parsed("server_mspt", cachedMspt != null ? cachedMspt : "0.0"),
                Placeholder.parsed("time", inGameTime),
                Placeholder.parsed("date", dateStr)
        );
    }

    private EffectiveRank resolveEffectiveRank(Player player) {
        if (rankService != null) {
            try {
                EffectiveRank rank = rankService.getCachedPlayerEffectiveRank(player.getUniqueId());
                if (rank != null && !rank.primaryGroupId().equals("default")) return rank;

                CompletableFuture<EffectiveRank> future = rankService.getPlayerEffectiveRank(player.getUniqueId());
                if (future != null && future.isDone() && !future.isCompletedExceptionally()) {
                    EffectiveRank fRank = future.getNow(null);
                    if (fRank != null) return fRank;
                }
                if (rank != null) return rank;
            } catch (Exception ignored) {}
        }
        return new EffectiveRank(
                "Default",
                "default",
                player.isOp() ? "Operator" : "Player",
                player.isOp() ? 1000 : 0,
                player.isOp() ? "<red>[Admin]</red> " : "<gray>[Player]</gray> ",
                "",
                Map.of(),
                false,
                0
        );
    }
}
