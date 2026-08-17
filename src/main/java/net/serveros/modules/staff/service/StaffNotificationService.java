package net.serveros.modules.staff.service;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.staff.model.StaffPreferences;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service managing event-driven staff alerts based on individual preferences.
 */
public class StaffNotificationService {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final Map<UUID, StaffPreferences> preferencesCache = new ConcurrentHashMap<>();
    private final ExecutorService ioExecutor = Executors.newVirtualThreadPerTaskExecutor();

    public StaffNotificationService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
    }

    public StaffPreferences getPreferences(UUID staffUuid) {
        if (staffUuid == null) return null;
        return preferencesCache.computeIfAbsent(staffUuid, StaffPreferences::defaults);
    }

    public CompletableFuture<StaffPreferences> loadPreferences(UUID staffUuid) {
        if (staffUuid == null) return CompletableFuture.completedFuture(null);

        StaffPreferences cached = preferencesCache.get(staffUuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached);
        }

        return storageService.loadData("staff-preferences", staffUuid.toString()).thenApplyAsync(optData -> {
            if (optData.isPresent()) {
                StaffPreferences prefs = StaffPreferences.deserialize(optData.get());
                if (prefs != null) {
                    preferencesCache.put(staffUuid, prefs);
                    return prefs;
                }
            }
            StaffPreferences def = StaffPreferences.defaults(staffUuid);
            preferencesCache.put(staffUuid, def);
            return def;
        }, ioExecutor);
    }

    public CompletableFuture<Void> savePreferences(StaffPreferences prefs) {
        if (prefs == null) return CompletableFuture.completedFuture(null);
        preferencesCache.put(prefs.staffUuid(), prefs);
        return storageService.saveData("staff-preferences", prefs.staffUuid().toString(), prefs.serialize());
    }

    public void notifyJoin(Player player) {
        notifySubscribers("staff.notify.join", prefs -> prefs.joinNotifications(),
                net.serveros.core.message.PlaceholderRegistry.of("player", player.getName()));
    }

    public void notifyQuit(Player player) {
        notifySubscribers("staff.notify.quit", prefs -> prefs.quitNotifications(),
                net.serveros.core.message.PlaceholderRegistry.of("player", player.getName()));
    }

    public void notifyFreeze(String actor, String target, boolean frozen) {
        notifySubscribers(frozen ? "staff.notify.freeze" : "staff.notify.unfreeze",
                prefs -> prefs.freezeNotifications(),
                net.serveros.core.message.PlaceholderRegistry.of("staff", actor),
                net.serveros.core.message.PlaceholderRegistry.of("player", target));
    }

    public void notifyVanish(Player staff, boolean vanished) {
        notifySubscribers(vanished ? "staff.notify.vanish-on" : "staff.notify.vanish-off",
                prefs -> prefs.vanishNotifications(),
                net.serveros.core.message.PlaceholderRegistry.of("player", staff.getName()));
    }

    public void notifySubscribers(String messageKey, java.util.function.Predicate<StaffPreferences> filter, TagResolver... resolvers) {
        if (plugin.getServer() == null) return;
        for (Player staff : plugin.getServer().getOnlinePlayers()) {
            if (staff.hasPermission("serveros.staff.notifications")) {
                StaffPreferences prefs = getPreferences(staff.getUniqueId());
                if (prefs != null && filter.test(prefs)) {
                    plugin.getMessageService().send(staff, messageKey, resolvers);
                }
            }
        }
    }

    public void clear(UUID staffUuid) {
        if (staffUuid != null) {
            preferencesCache.remove(staffUuid);
        }
    }

    public void shutdown() {
        preferencesCache.clear();
        ioExecutor.shutdown();
    }
}
