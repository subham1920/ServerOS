package net.serveros.modules.tablist.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.staff.service.VanishService;
import net.serveros.modules.tablist.adapter.TablistPlatformAdapter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Renderer for evaluating dynamic, multi-line tablist header and footer components.
 */
public class HeaderFooterRenderer {

    private final ServerOSPlugin plugin;
    private final TablistPlatformAdapter adapter;
    private final VanishService vanishService;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public HeaderFooterRenderer(ServerOSPlugin plugin, TablistPlatformAdapter adapter, VanishService vanishService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.adapter = Objects.requireNonNull(adapter, "adapter cannot be null");
        this.vanishService = vanishService;
    }

    /**
     * Renders multi-line MiniMessage strings into a single joined Component.
     */
    public Component renderLines(Player viewer, List<String> lines, String cachedTps) {
        if (lines == null || lines.isEmpty() || viewer == null) {
            return Component.empty();
        }

        TagResolver resolver = createViewerResolver(viewer, cachedTps);
        List<Component> renderedLines = new ArrayList<>(lines.size());

        for (String line : lines) {
            if (line == null) continue;
            renderedLines.add(miniMessage.deserialize(line, resolver));
        }

        return Component.join(net.kyori.adventure.text.JoinConfiguration.newlines(), renderedLines);
    }

    /**
     * Builds the comprehensive TagResolver containing viewer-specific and server placeholders.
     */
    public TagResolver createViewerResolver(Player viewer, String cachedTps) {
        int totalOnline = (plugin.getServer() != null) ? plugin.getServer().getOnlinePlayers().size() : 0;
        int maxPlayers = (plugin.getServer() != null) ? plugin.getServer().getMaxPlayers() : 0;
        int visibleCount = calculateVisiblePlayerCount(viewer, totalOnline);
        int ping = adapter.getPing(viewer);
        String worldName = (viewer.getWorld() != null) ? viewer.getWorld().getName() : "world";

        PlaceholderRegistry registry = plugin.getMessageService().getPlaceholderRegistry();

        return registry.buildResolver(
                Placeholder.parsed("player", viewer.getName()),
                Placeholder.parsed("display_name", viewer.getName()),
                Placeholder.parsed("ping", String.valueOf(ping)),
                Placeholder.parsed("world", worldName),
                Placeholder.parsed("world_name", worldName),
                Placeholder.parsed("online_players", String.valueOf(totalOnline)),
                Placeholder.parsed("visible_players", String.valueOf(visibleCount)),
                Placeholder.parsed("max_players", String.valueOf(maxPlayers)),
                Placeholder.parsed("server_tps", cachedTps != null ? cachedTps : "20.00")
        );
    }

    private int calculateVisiblePlayerCount(Player viewer, int totalOnline) {
        if (vanishService == null || plugin.getServer() == null) {
            return totalOnline;
        }

        int hiddenFromViewer = 0;
        for (Player target : plugin.getServer().getOnlinePlayers()) {
            if (target.equals(viewer)) continue;
            if (vanishService.isVanished(target)) {
                // If viewer cannot see vanished target, increment hidden counter
                if (!vanishService.canSeeVanished(viewer, 1000)) { // General vanish see check
                    hiddenFromViewer++;
                }
            }
        }

        return Math.max(1, totalOnline - hiddenFromViewer);
    }
}
