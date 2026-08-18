package net.serveros.modules.tablist.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import net.serveros.modules.tablist.model.TablistConfig;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;

/**
 * Formats individual player tablist display names incorporating rank prefixes,
 * suffixes, staff badges, vanity indicators, and ping.
 */
public class PlayerListRenderer {

    private final ServerOSPlugin plugin;
    private final TablistPlatformAdapter adapter;
    private final RankService rankService;
    private final VanishService vanishService;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public PlayerListRenderer(
            ServerOSPlugin plugin,
            TablistPlatformAdapter adapter,
            RankService rankService,
            VanishService vanishService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.adapter = Objects.requireNonNull(adapter, "adapter cannot be null");
        this.rankService = rankService;
        this.vanishService = vanishService;
    }

    /**
     * Renders the tablist display name Component for a target player.
     *
     * @param target The player being rendered
     * @param config Active tablist configuration
     * @return Formatted Adventure Component
     */
    public Component renderPlayerListName(Player target, TablistConfig config) {
        if (target == null || !target.isOnline()) {
            return Component.empty();
        }

        EffectiveRank rank = resolveEffectiveRank(target);
        boolean isStaff = target.hasPermission("serveros.staff.mode") || rank.weight() >= 500;
        boolean isVanished = (vanishService != null) && vanishService.isVanished(target);

        StringBuilder templateBuilder = new StringBuilder();

        // 1. Vanished indicator
        if (isVanished && config.vanishedIndicatorEnabled()) {
            templateBuilder.append(config.vanishedIndicatorText());
        }

        // 2. Staff indicator
        if (isStaff && config.staffIndicatorEnabled() && !isVanished) {
            templateBuilder.append(config.staffIndicatorText());
        }

        // 3. Name format
        templateBuilder.append(config.nameFormat());

        // 4. Ping format
        if (config.showPing()) {
            templateBuilder.append(config.pingFormat());
        }

        int ping = adapter.getPing(target);
        String worldName = (target.getWorld() != null) ? target.getWorld().getName() : "world";

        TagResolver resolver = TagResolver.resolver(
                Placeholder.parsed("player", target.getName()),
                Placeholder.parsed("display_name", target.getName()),
                Placeholder.parsed("rank", rank.displayName()),
                Placeholder.parsed("rank_prefix", rank.prefix()),
                Placeholder.parsed("rank_suffix", rank.suffix()),
                Placeholder.parsed("rank_weight", String.valueOf(rank.weight())),
                Placeholder.parsed("ping", String.valueOf(ping)),
                Placeholder.parsed("world", worldName)
        );

        return miniMessage.deserialize(templateBuilder.toString(), resolver);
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
                java.util.Map.of(),
                false,
                0
        );
    }
}
