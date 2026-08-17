package net.serveros.modules.homes.gui;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.homes.model.HomeResult;
import net.serveros.modules.homes.service.HomeService;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Interactive chat-based home creation session handler with timeout and cancellation safeguards.
 */
public class HomeCreationPrompt implements Listener {

    private static final long SESSION_TIMEOUT_MILLIS = 60_000L; // 60 seconds

    private final ServerOSPlugin plugin;
    private final HomeService homeService;
    private final Map<UUID, Long> activeSessions = new ConcurrentHashMap<>();

    public HomeCreationPrompt(ServerOSPlugin plugin, HomeService homeService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.homeService = Objects.requireNonNull(homeService, "homeService cannot be null");
    }

    /**
     * Starts an interactive home creation prompt for a player.
     *
     * @param player Target player
     */
    public void startPrompt(Player player) {
        Objects.requireNonNull(player, "player cannot be null");

        int maxHomes = homeService.getMaxHomes(player);
        homeService.getHomes(player.getUniqueId()).thenAccept(currentHomes -> {
            if (currentHomes.size() >= maxHomes) {
                String limitStr = maxHomes == Integer.MAX_VALUE ? "Unlimited" : String.valueOf(maxHomes);
                plugin.getMessageService().send(player, "homes.limit-reached", PlaceholderRegistry.of("limit", limitStr));
                return;
            }

            plugin.getServer().getScheduler().runTask(plugin, () -> {
                player.closeInventory();
                activeSessions.put(player.getUniqueId(), System.currentTimeMillis());
                plugin.getMessageService().send(player, "homes.prompt.enter-name");
            });
        });
    }

    /**
     * Modern Paper AsyncChatEvent handler.
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onPaperChat(AsyncChatEvent event) {
        Player player = event.getPlayer();
        if (!isSessionActive(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);
        String rawText = PlainTextComponentSerializer.plainText().serialize(event.message()).trim();
        processInput(player, rawText);
    }

    /**
     * Spigot AsyncPlayerChatEvent fallback.
     */
    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onSpigotChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        if (!isSessionActive(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);
        processInput(player, event.getMessage().trim());
    }

    private void processInput(Player player, String input) {
        activeSessions.remove(player.getUniqueId());

        if (input.equalsIgnoreCase("cancel")) {
            plugin.getMessageService().send(player, "homes.prompt.cancelled");
            return;
        }

        Location location = player.getLocation();
        homeService.setHome(player, input, location).thenAccept(result -> {
            switch (result) {
                case SUCCESS -> plugin.getMessageService().send(player, "homes.created-success", PlaceholderRegistry.of("home", input));
                case DUPLICATE_NAME -> plugin.getMessageService().send(player, "homes.duplicate-name", PlaceholderRegistry.of("home", input));
                case NAME_TOO_LONG -> plugin.getMessageService().send(player, "homes.name-too-long", PlaceholderRegistry.of("max", homeService.getMaxNameLength()));
                case INVALID_NAME -> plugin.getMessageService().send(player, "homes.invalid-name");
                case LIMIT_REACHED -> {
                    int max = homeService.getMaxHomes(player);
                    plugin.getMessageService().send(player, "homes.limit-reached", PlaceholderRegistry.of("limit", max == Integer.MAX_VALUE ? "Unlimited" : String.valueOf(max)));
                }
                case INVALID_LOCATION -> plugin.getMessageService().send(player, "homes.invalid-location");
                case STORAGE_ERROR -> plugin.getMessageService().send(player, "homes.storage-error");
            }
        });
    }

    private boolean isSessionActive(UUID playerUuid) {
        Long startedAt = activeSessions.get(playerUuid);
        if (startedAt == null) {
            return false;
        }
        if (System.currentTimeMillis() - startedAt > SESSION_TIMEOUT_MILLIS) {
            activeSessions.remove(playerUuid);
            return false;
        }
        return true;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerQuit(PlayerQuitEvent event) {
        activeSessions.remove(event.getPlayer().getUniqueId());
    }

    public void cancelPrompt(UUID playerUuid) {
        activeSessions.remove(playerUuid);
    }
}
