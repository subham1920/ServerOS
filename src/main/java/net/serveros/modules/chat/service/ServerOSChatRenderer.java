package net.serveros.modules.chat.service;

import io.papermc.paper.chat.ChatRenderer;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.model.ChatConfig;
import net.serveros.modules.ranks.model.EffectiveRank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;

/**
 * Viewer-aware Adventure ChatRenderer providing rank formatting, interactive hover/click
 * display names, channel formatting, and staff spy indicators without altering signed chat semantics.
 */
public class ServerOSChatRenderer implements ChatRenderer {

    private final ServerOSPlugin plugin;
    private final RankService rankService;
    private final ChatConfig config;
    private final ChatChannel channel;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ServerOSChatRenderer(
            ServerOSPlugin plugin,
            RankService rankService,
            ChatConfig config,
            ChatChannel channel
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.rankService = rankService;
        this.config = Objects.requireNonNull(config, "config cannot be null");
        this.channel = channel != null ? channel : ChatChannel.GLOBAL;
    }

    @Override
    public Component render(Player source, Component sourceDisplayName, Component message, Audience viewer) {
        if (source == null) return message;

        EffectiveRank rank = resolveRank(source);
        String worldName = (source.getWorld() != null) ? source.getWorld().getName() : "world";
        int ping = source.getPing();

        // 1. Build Interactive Display Name Component
        Component interactiveName = buildInteractiveDisplayName(source, rank, worldName, ping);

        // 2. Select Format Template
        String formatTemplate;
        if (channel == ChatChannel.LOCAL && config.localChatEnabled()) {
            formatTemplate = config.localChatFormat();
        } else {
            formatTemplate = config.rankFormats().getOrDefault(rank.primaryGroupId(), config.defaultFormat());
        }

        // 3. Check Spy Indicator
        boolean isSpyViewer = (viewer instanceof Player pViewer)
                && pViewer.hasPermission("serveros.chat.spy")
                && !pViewer.equals(source)
                && isOutOfLocalRadius(source, pViewer);

        String spyPrefix = isSpyViewer ? "<dark_gray>[<red>SPY</red>]</dark_gray> " : "";

        // 4. Build Resolver
        PlaceholderRegistry registry = plugin.getMessageService().getPlaceholderRegistry();
        TagResolver resolver = registry.buildResolver(
                Placeholder.component("display_name", interactiveName),
                Placeholder.parsed("player", source.getName()),
                Placeholder.parsed("rank", rank.displayName()),
                Placeholder.parsed("rank_prefix", rank.prefix()),
                Placeholder.parsed("rank_suffix", rank.suffix()),
                Placeholder.parsed("rank_weight", String.valueOf(rank.weight())),
                Placeholder.parsed("world", worldName),
                Placeholder.parsed("ping", String.valueOf(ping)),
                Placeholder.component("message", message)
        );

        return miniMessage.deserialize(spyPrefix + formatTemplate, resolver);
    }

    private Component buildInteractiveDisplayName(Player source, EffectiveRank rank, String worldName, int ping) {
        String baseName = source.getName();
        Component nameComp = Component.text(baseName);

        // Hover Event
        if (config.hoverEnabled() && !config.hoverLines().isEmpty()) {
            List<Component> hoverLines = new ArrayList<>();
            TagResolver hoverResolver = TagResolver.resolver(
                    Placeholder.parsed("player", baseName),
                    Placeholder.parsed("rank", rank.displayName()),
                    Placeholder.parsed("world", worldName),
                    Placeholder.parsed("ping", String.valueOf(ping))
            );

            for (String line : config.hoverLines()) {
                hoverLines.add(miniMessage.deserialize(line, hoverResolver));
            }

            Component combinedHover = Component.join(net.kyori.adventure.text.JoinConfiguration.newlines(), hoverLines);
            nameComp = nameComp.hoverEvent(HoverEvent.showText(combinedHover));
        }

        // Click Event
        if (config.clickSuggestCommand() != null && !config.clickSuggestCommand().isBlank()) {
            String cmd = config.clickSuggestCommand().replace("<player>", baseName);
            nameComp = nameComp.clickEvent(ClickEvent.suggestCommand(cmd));
        }

        return nameComp;
    }

    private boolean isOutOfLocalRadius(Player source, Player viewer) {
        if (channel != ChatChannel.LOCAL || !config.localChatEnabled()) return false;
        Location sLoc = source.getLocation();
        Location vLoc = viewer.getLocation();
        if (sLoc.getWorld() == null || vLoc.getWorld() == null || !sLoc.getWorld().equals(vLoc.getWorld())) {
            return true;
        }
        return sLoc.distanceSquared(vLoc) > (config.localChatRadius() * config.localChatRadius());
    }

    private EffectiveRank resolveRank(Player player) {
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
