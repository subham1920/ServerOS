package net.serveros.modules.warps.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.warps.model.WarpAccessType;
import net.serveros.modules.warps.model.WarpResult;
import net.serveros.modules.warps.service.WarpService;
import net.serveros.modules.warps.service.WarpTeleportService;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scheduler.BukkitTask;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Interactive chat session handler guiding players through multi-step warp creation.
 */
public class WarpCreationPrompt implements Listener {

    private final ServerOSPlugin plugin;
    private final WarpService warpService;
    private final WarpTeleportService teleportService;

    private final Map<UUID, CreationSession> activeSessions = new ConcurrentHashMap<>();

    public WarpCreationPrompt(ServerOSPlugin plugin, WarpService warpService, WarpTeleportService teleportService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.warpService = Objects.requireNonNull(warpService, "warpService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
    }

    private static class CreationSession {
        final Location location;
        final BukkitTask timeoutTask;
        int step = 1; // 1 = name, 2 = description
        String warpName;

        CreationSession(Location location, BukkitTask timeoutTask) {
            this.location = location;
            this.timeoutTask = timeoutTask;
        }
    }

    public void startPrompt(Player player) {
        cancelPrompt(player.getUniqueId(), false);

        Location loc = player.getLocation().clone();
        plugin.getMessageService().send(player, "warps.prompt.enter-name");

        BukkitTask task = plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            CreationSession expired = activeSessions.remove(player.getUniqueId());
            if (expired != null && player.isOnline()) {
                plugin.getMessageService().send(player, "warps.prompt.cancelled");
            }
        }, 20L * 60L);

        activeSessions.put(player.getUniqueId(), new CreationSession(loc, task));
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        CreationSession session = activeSessions.get(player.getUniqueId());
        if (session == null) return;

        event.setCancelled(true);
        String message = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();

        if (message.equalsIgnoreCase("cancel")) {
            cancelPrompt(player.getUniqueId(), true);
            return;
        }

        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (session.step == 1) {
                // Name validation
                if (message.isBlank() || message.length() > warpService.getMaxNameLength()) {
                    plugin.getMessageService().send(player, "warps.name-too-long", PlaceholderRegistry.of("max", warpService.getMaxNameLength()));
                    return;
                }

                if (warpService.getWarp(message).isPresent()) {
                    plugin.getMessageService().send(player, "warps.duplicate-name", PlaceholderRegistry.of("warp", message));
                    return;
                }

                session.warpName = message;
                session.step = 2;
                plugin.getMessageService().send(player, "warps.prompt.enter-description", PlaceholderRegistry.of("warp", message));
            } else if (session.step == 2) {
                String description = message.equalsIgnoreCase("skip") ? "" : message;
                activeSessions.remove(player.getUniqueId());
                session.timeoutTask.cancel();

                warpService.createWarp(
                        player,
                        session.warpName,
                        description,
                        Material.ENDER_PEARL,
                        session.location,
                        WarpAccessType.PUBLIC,
                        null
                ).thenAccept(result -> {
                    if (result == WarpResult.SUCCESS) {
                        teleportService.playSound(player, "warp-created", Sound.BLOCK_NOTE_BLOCK_BELL);
                        plugin.getMessageService().send(player, "warps.created-success", PlaceholderRegistry.of("warp", session.warpName));
                    } else if (result == WarpResult.LIMIT_REACHED) {
                        plugin.getMessageService().send(player, "warps.limit-reached", PlaceholderRegistry.of("limit", warpService.getMaxWarps(player)));
                    } else {
                        plugin.getMessageService().send(player, "warps.create-failed");
                    }
                });
            }
        });
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent event) {
        cancelPrompt(event.getPlayer().getUniqueId(), false);
    }

    public void cancelPrompt(UUID playerUuid, boolean notify) {
        CreationSession session = activeSessions.remove(playerUuid);
        if (session != null) {
            session.timeoutTask.cancel();
            if (notify) {
                Player player = plugin.getServer().getPlayer(playerUuid);
                if (player != null && player.isOnline()) {
                    plugin.getMessageService().send(player, "warps.prompt.cancelled");
                }
            }
        }
    }

    public void shutdown() {
        for (CreationSession session : activeSessions.values()) {
            session.timeoutTask.cancel();
        }
        activeSessions.clear();
    }
}
