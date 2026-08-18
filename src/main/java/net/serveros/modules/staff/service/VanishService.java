package net.serveros.modules.staff.service;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.players.authority.StaffAuthorityService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Four-layer vanish management service handling visibility, interaction locks,
 * environmental protections, and notification suppression.
 */
public class VanishService {

    private final ServerOSPlugin plugin;
    private final StaffAuthorityService authorityService;
    private final Set<UUID> vanishedPlayers = ConcurrentHashMap.newKeySet();

    public VanishService(ServerOSPlugin plugin, StaffAuthorityService authorityService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.authorityService = authorityService;
    }

    public boolean isVanished(UUID uuid) {
        return uuid != null && vanishedPlayers.contains(uuid);
    }

    public boolean isVanished(Player player) {
        return player != null && isVanished(player.getUniqueId());
    }

    public void setVanished(Player staff, boolean vanish) {
        if (staff == null) return;
        UUID uuid = staff.getUniqueId();

        if (vanish) {
            vanishedPlayers.add(uuid);
            applyVisibility(staff);
            plugin.getMessageService().send(staff, "staff.vanish.enabled");
        } else {
            vanishedPlayers.remove(uuid);
            revealPlayer(staff);
            plugin.getMessageService().send(staff, "staff.vanish.disabled");
        }
    }

    public void applyVisibility(Player vanished) {
        if (vanished == null || plugin.getServer() == null) return;
        var authResolver = plugin.getAuthorityResolver();
        int vanishedAuthority = (authResolver != null) ? authResolver.getAuthority(vanished) : ((authorityService != null) ? authorityService.getAuthority(vanished) : 0);

        for (Player viewer : plugin.getServer().getOnlinePlayers()) {
            if (viewer.equals(vanished)) continue;

            if (canSeeVanished(viewer, vanishedAuthority)) {
                viewer.showPlayer(plugin, vanished);
            } else {
                viewer.hidePlayer(plugin, vanished);
            }
        }
    }

    public void revealPlayer(Player vanished) {
        if (vanished == null || plugin.getServer() == null) return;
        for (Player viewer : plugin.getServer().getOnlinePlayers()) {
            if (!viewer.equals(vanished)) {
                viewer.showPlayer(plugin, vanished);
            }
        }
    }

    public void updateViewerVisibility(Player viewer) {
        if (viewer == null || plugin.getServer() == null) return;
        var authResolver = plugin.getAuthorityResolver();
        int viewerAuthority = (authResolver != null) ? authResolver.getAuthority(viewer) : ((authorityService != null) ? authorityService.getAuthority(viewer) : 0);
        boolean hasSeePerm = viewer.hasPermission("serveros.staff.vanish.see");

        for (UUID vanishedUuid : vanishedPlayers) {
            Player vanished = plugin.getServer().getPlayer(vanishedUuid);
            if (vanished != null && vanished.isOnline() && !vanished.equals(viewer)) {
                int targetAuthority = (authResolver != null) ? authResolver.getAuthority(vanished) : ((authorityService != null) ? authorityService.getAuthority(vanished) : 0);
                if (hasSeePerm && viewerAuthority >= targetAuthority) {
                    viewer.showPlayer(plugin, vanished);
                } else {
                    viewer.hidePlayer(plugin, vanished);
                }
            }
        }
    }

    public boolean canSeeVanished(Player viewer, int vanishedAuthority) {
        if (viewer == null) return false;
        if (!viewer.hasPermission("serveros.staff.vanish.see")) {
            return false;
        }
        var authResolver = plugin.getAuthorityResolver();
        int viewerAuthority = (authResolver != null) ? authResolver.getAuthority(viewer) : ((authorityService != null) ? authorityService.getAuthority(viewer) : 0);
        return viewerAuthority >= vanishedAuthority;
    }

    public Set<UUID> getVanishedPlayers() {
        return Collections.unmodifiableSet(vanishedPlayers);
    }

    public void clear(UUID uuid) {
        if (uuid != null) {
            vanishedPlayers.remove(uuid);
        }
    }

    public void shutdown() {
        if (plugin.getServer() != null) {
            for (UUID uuid : vanishedPlayers) {
                Player player = plugin.getServer().getPlayer(uuid);
                if (player != null && player.isOnline()) {
                    revealPlayer(player);
                }
            }
        }
        vanishedPlayers.clear();
    }
}
