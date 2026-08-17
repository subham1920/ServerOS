package net.serveros.modules.staff.service;

import net.serveros.ServerOSPlugin;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing seamless player spectator perspective viewing and deterministic cleanup.
 */
public class SpectateService {

    private final ServerOSPlugin plugin;
    private final Map<UUID, SpectateState> activeSpectators = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> targetToSpectators = new ConcurrentHashMap<>();

    public SpectateService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
    }

    public boolean isSpectating(UUID staffUuid) {
        return staffUuid != null && activeSpectators.containsKey(staffUuid);
    }

    public UUID getSpectatorTarget(UUID staffUuid) {
        SpectateState state = activeSpectators.get(staffUuid);
        return state != null ? state.targetUuid : null;
    }

    public boolean startSpectating(Player staff, Player target) {
        if (staff == null || target == null || staff.equals(target)) return false;

        UUID staffUuid = staff.getUniqueId();
        UUID targetUuid = target.getUniqueId();

        // Save pre-spectate location and gamemode
        Location returnLocation = staff.getLocation().clone();
        GameMode returnGameMode = staff.getGameMode();

        activeSpectators.put(staffUuid, new SpectateState(targetUuid, returnLocation, returnGameMode));
        targetToSpectators.computeIfAbsent(targetUuid, k -> ConcurrentHashMap.newKeySet()).add(staffUuid);

        staff.setGameMode(GameMode.SPECTATOR);
        staff.setSpectatorTarget(target);

        plugin.getMessageService().send(staff, "staff.spectate.started",
                net.serveros.core.message.PlaceholderRegistry.of("player", target.getName()));
        return true;
    }

    public void stopSpectating(Player staff) {
        if (staff == null) return;
        UUID staffUuid = staff.getUniqueId();
        SpectateState state = activeSpectators.remove(staffUuid);

        if (state != null) {
            var spectatorSet = targetToSpectators.get(state.targetUuid);
            if (spectatorSet != null) {
                spectatorSet.remove(staffUuid);
                if (spectatorSet.isEmpty()) targetToSpectators.remove(state.targetUuid);
            }

            staff.setSpectatorTarget(null);
            staff.setGameMode(state.returnGameMode != null ? state.returnGameMode : GameMode.SURVIVAL);

            if (state.returnLocation != null && state.returnLocation.getWorld() != null) {
                staff.teleport(state.returnLocation);
            }

            plugin.getMessageService().send(staff, "staff.spectate.stopped");
        }
    }

    public void handleTargetDisconnect(Player target) {
        if (target == null) return;
        UUID targetUuid = target.getUniqueId();
        var spectators = targetToSpectators.remove(targetUuid);
        if (spectators == null || plugin.getServer() == null) return;

        for (UUID staffUuid : spectators) {
            Player staff = plugin.getServer().getPlayer(staffUuid);
            if (staff != null && staff.isOnline()) {
                stopSpectating(staff);
                plugin.getMessageService().send(staff, "staff.spectate.target-disconnected",
                        net.serveros.core.message.PlaceholderRegistry.of("player", target.getName()));
            } else {
                activeSpectators.remove(staffUuid);
            }
        }
    }

    public void handleTargetDeath(Player target) {
        if (target == null) return;
        UUID targetUuid = target.getUniqueId();
        var spectators = targetToSpectators.get(targetUuid);
        if (spectators == null || plugin.getServer() == null) return;

        for (UUID staffUuid : spectators) {
            Player staff = plugin.getServer().getPlayer(staffUuid);
            if (staff != null && staff.isOnline()) {
                staff.setSpectatorTarget(null);
            }
        }
    }

    public void cleanupAll() {
        if (plugin.getServer() != null) {
            for (UUID staffUuid : activeSpectators.keySet()) {
                Player staff = plugin.getServer().getPlayer(staffUuid);
                if (staff != null && staff.isOnline()) {
                    stopSpectating(staff);
                }
            }
        }
        activeSpectators.clear();
        targetToSpectators.clear();
    }

    public record SpectateState(UUID targetUuid, Location returnLocation, GameMode returnGameMode) {}
}
