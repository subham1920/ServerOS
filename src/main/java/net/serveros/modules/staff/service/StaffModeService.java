package net.serveros.modules.staff.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import net.serveros.modules.staff.model.StaffModeState;
import net.serveros.modules.staff.model.StaffPreferences;
import net.serveros.modules.staff.model.StaffSession;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Primary coordinator managing Staff Mode state transitions, atomic entry/exit pipelines,
 * and crash recovery integration.
 */
public class StaffModeService {

    private final ServerOSPlugin plugin;
    private final StaffInventoryService inventoryService;
    private final VanishService vanishService;
    private final SpectateService spectateService;
    private final StaffChatService staffChatService;
    private final StaffNotificationService notificationService;
    private final StaffRecoveryService recoveryService;
    private final PlayerUtilityService playerUtilityService;

    private final ServerOSLogger logger = new ServerOSLogger("Staff:Mode");
    private final Map<UUID, StaffSession> activeSessions = new ConcurrentHashMap<>();
    private final Map<UUID, StaffModeState> stateMap = new ConcurrentHashMap<>();
    private final Map<UUID, AtomicInteger> versionCounters = new ConcurrentHashMap<>();

    public StaffModeService(
            ServerOSPlugin plugin,
            StaffInventoryService inventoryService,
            VanishService vanishService,
            SpectateService spectateService,
            StaffChatService staffChatService,
            StaffNotificationService notificationService,
            StaffRecoveryService recoveryService,
            PlayerUtilityService playerUtilityService
    ) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.inventoryService = Objects.requireNonNull(inventoryService, "inventoryService cannot be null");
        this.vanishService = Objects.requireNonNull(vanishService, "vanishService cannot be null");
        this.spectateService = Objects.requireNonNull(spectateService, "spectateService cannot be null");
        this.staffChatService = Objects.requireNonNull(staffChatService, "staffChatService cannot be null");
        this.notificationService = Objects.requireNonNull(notificationService, "notificationService cannot be null");
        this.recoveryService = Objects.requireNonNull(recoveryService, "recoveryService cannot be null");
        this.playerUtilityService = playerUtilityService;
    }

    public StaffModeState getState(UUID staffUuid) {
        return stateMap.getOrDefault(staffUuid, StaffModeState.DISABLED);
    }

    public boolean isInStaffMode(UUID staffUuid) {
        return getState(staffUuid) == StaffModeState.ENABLED;
    }

    public boolean isInStaffMode(Player player) {
        return player != null && isInStaffMode(player.getUniqueId());
    }

    public Optional<StaffSession> getSession(UUID staffUuid) {
        return Optional.ofNullable(activeSessions.get(staffUuid));
    }

    /**
     * Atomically enters Staff Mode for the player.
     * Sequence: Capture -> Validate -> Persist -> Confirm -> Replace Inventory -> Enable.
     */
    public CompletableFuture<Boolean> enterStaffMode(Player staff) {
        if (staff == null || !staff.isOnline()) {
            return CompletableFuture.completedFuture(false);
        }

        UUID uuid = staff.getUniqueId();
        StaffModeState currentState = getState(uuid);

        if (currentState != StaffModeState.DISABLED) {
            logger.warn("Staff member " + staff.getName() + " attempted double-entry in state " + currentState);
            return CompletableFuture.completedFuture(false);
        }

        stateMap.put(uuid, StaffModeState.ENABLING);
        UUID sessionUuid = UUID.randomUUID();
        int version = versionCounters.computeIfAbsent(uuid, k -> new AtomicInteger(0)).incrementAndGet();

        // 1. Capture exact in-memory survival-state snapshot
        Location loc = staff.getLocation();
        StaffSession session = new StaffSession(
                uuid,
                sessionUuid,
                version,
                System.currentTimeMillis(),
                "1.0.0",
                StaffModeState.ENABLING,
                inventoryService.serializeMainInventory(staff),
                inventoryService.serializeArmor(staff),
                inventoryService.serializeOffhand(staff),
                staff.getGameMode(),
                loc.getWorld() != null ? loc.getWorld().getUID() : null,
                loc.getWorld() != null ? loc.getWorld().getName() : null,
                loc.getX(),
                loc.getY(),
                loc.getZ(),
                loc.getYaw(),
                loc.getPitch(),
                staff.getHealth(),
                staff.getFoodLevel(),
                staff.getSaturation(),
                staff.getExp(),
                staff.getLevel(),
                staff.getAllowFlight(),
                staff.isFlying(),
                staff.getFireTicks(),
                staff.getFallDistance(),
                vanishService.isVanished(uuid),
                staffChatService.isToggled(uuid),
                spectateService.getSpectatorTarget(uuid)
        );

        // 2. Asynchronously persist recovery record BEFORE modifying inventory
        return recoveryService.persistSession(session).thenApply(v -> {
            // Check persistence success
            return true;
        }).exceptionally(ex -> {
            logger.severe("Failed to persist staff session recovery for " + staff.getName() + "; aborting entry!", ex);
            return false;
        }).thenCompose(persisted -> {
            CompletableFuture<Boolean> result = new CompletableFuture<>();

            Runnable mainTask = () -> {
                if (!persisted || !staff.isOnline()) {
                    stateMap.put(uuid, StaffModeState.DISABLED);
                    plugin.getMessageService().send(staff, "staff.mode.enter-failed");
                    result.complete(false);
                    return;
                }

                // 3. Persisted successfully -> Execute inventory replacement on main thread
                staff.getInventory().clear();
                inventoryService.equipStaffHotbar(staff, sessionUuid);

                // Enable flight and staff properties
                staff.setAllowFlight(true);
                staff.setFlying(true);
                staff.setGameMode(GameMode.CREATIVE);

                StaffPreferences prefs = notificationService.getPreferences(uuid);
                if (prefs != null && prefs.autoVanishOnEntry()) {
                    vanishService.setVanished(staff, true);
                }

                activeSessions.put(uuid, session);
                stateMap.put(uuid, StaffModeState.ENABLED);

                plugin.getMessageService().send(staff, "staff.mode.enabled");
                result.complete(true);
            };

            if (plugin.getServer() != null) {
                plugin.getServer().getScheduler().runTask(plugin, mainTask);
            } else {
                mainTask.run();
            }

            return result;
        });
    }

    /**
     * Atomically exits Staff Mode and restores survival inventory and state.
     */
    public CompletableFuture<Boolean> exitStaffMode(Player staff) {
        if (staff == null) {
            return CompletableFuture.completedFuture(false);
        }

        UUID uuid = staff.getUniqueId();
        StaffModeState currentState = getState(uuid);

        if (currentState != StaffModeState.ENABLED) {
            logger.warn("Staff member " + staff.getName() + " attempted exit in state " + currentState);
            return CompletableFuture.completedFuture(false);
        }

        stateMap.put(uuid, StaffModeState.DISABLING);
        StaffSession session = activeSessions.remove(uuid);

        if (session == null) {
            // Try loading from recovery service
            return recoveryService.loadSession(uuid).thenCompose(opt -> {
                if (opt.isPresent()) {
                    return restoreFromSession(staff, opt.get());
                } else {
                    stateMap.put(uuid, StaffModeState.DISABLED);
                    return CompletableFuture.completedFuture(false);
                }
            });
        }

        return restoreFromSession(staff, session);
    }

    private CompletableFuture<Boolean> restoreFromSession(Player staff, StaffSession session) {
        UUID uuid = staff.getUniqueId();

        // 1. Cleanup spectator mode
        if (spectateService.isSpectating(uuid)) {
            spectateService.stopSpectating(staff);
        }

        // 2. Remove session-owned staff tools
        inventoryService.removeSessionTools(staff, session.sessionUuid());
        staff.getInventory().clear();

        // 3. Restore survival inventory
        inventoryService.restoreSurvivalInventory(staff, session);

        // 4. Restore vitals and gamemode
        staff.setGameMode(session.previousGameMode() != null ? session.previousGameMode() : GameMode.SURVIVAL);
        staff.setHealth(Math.min(session.savedHealth(), 20.0));
        staff.setFoodLevel(session.savedFoodLevel());
        staff.setSaturation(session.savedSaturation());
        staff.setExp(session.savedExp());
        staff.setLevel(session.savedLevel());
        staff.setAllowFlight(session.allowFlight());
        staff.setFlying(session.flying());
        staff.setFireTicks(session.fireTicks());
        staff.setFallDistance(session.fallDistance());

        // Reveal player if was not vanished before staff mode
        if (!session.vanished() && vanishService.isVanished(uuid)) {
            vanishService.setVanished(staff, false);
        }

        stateMap.put(uuid, StaffModeState.DISABLED);
        plugin.getMessageService().send(staff, "staff.mode.disabled");

        // 5. Delete recovery record asynchronously
        return recoveryService.deleteSession(uuid).thenApply(v -> true);
    }

    /**
     * Checks and restores pending recovery session on join.
     */
    public void handlePlayerJoinRecovery(Player player) {
        if (player == null) return;
        UUID uuid = player.getUniqueId();

        recoveryService.loadSession(uuid).thenAccept(optSession -> {
            if (optSession.isPresent()) {
                StaffSession session = optSession.get();
                logger.info("Detected pending staff session for reconnecting staff " + player.getName() + "; restoring survival state.");

                Runnable restoreTask = () -> {
                    stateMap.put(uuid, StaffModeState.RECOVERING);
                    inventoryService.removeSessionTools(player, session.sessionUuid());
                    player.getInventory().clear();
                    inventoryService.restoreSurvivalInventory(player, session);

                    player.setGameMode(session.previousGameMode() != null ? session.previousGameMode() : GameMode.SURVIVAL);
                    player.setHealth(Math.min(session.savedHealth(), 20.0));
                    player.setFoodLevel(session.savedFoodLevel());
                    player.setSaturation(session.savedSaturation());
                    player.setExp(session.savedExp());
                    player.setLevel(session.savedLevel());
                    player.setAllowFlight(session.allowFlight());
                    player.setFlying(session.flying());

                    stateMap.put(uuid, StaffModeState.DISABLED);
                    recoveryService.deleteSession(uuid);
                    plugin.getMessageService().send(player, "staff.mode.recovered-on-join");
                };

                if (plugin.getServer() != null) {
                    plugin.getServer().getScheduler().runTask(plugin, restoreTask);
                } else {
                    restoreTask.run();
                }
            }
        });
    }

    public void shutdown() {
        if (plugin.getServer() != null) {
            for (UUID uuid : activeSessions.keySet()) {
                Player staff = plugin.getServer().getPlayer(uuid);
                if (staff != null && staff.isOnline()) {
                    exitStaffMode(staff).join();
                }
            }
        }
        activeSessions.clear();
        stateMap.clear();
        versionCounters.clear();
    }
}
