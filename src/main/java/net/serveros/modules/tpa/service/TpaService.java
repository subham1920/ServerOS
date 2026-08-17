package net.serveros.modules.tpa.service;

import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.tpa.model.TpaRequest;
import net.serveros.modules.tpa.model.TpaResult;
import net.serveros.modules.tpa.model.TpaState;
import net.serveros.modules.tpa.model.TpaType;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Core TPA service managing in-memory request state machines, atomic CAS transitions,
 * toggle preferences persistence, and periodic expiration cleanup.
 */
public class TpaService {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final ServerOSLogger logger;

    private final Map<UUID, TpaRequest> requestsById = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> incomingByTarget = new ConcurrentHashMap<>();
    private final Map<UUID, Set<UUID>> outgoingByRequester = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> toggleCache = new ConcurrentHashMap<>();

    private BukkitTask expirationTask;
    private TpaTeleportService teleportService;

    public TpaService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.logger = new ServerOSLogger("TPA:Service");
    }

    public void init(TpaTeleportService teleportService) {
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        // Start 1-second periodic expiration cleanup task
        this.expirationTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::cleanupExpiredRequests, 20L, 20L);
        logger.debug("TPA expiration engine started.");
    }

    public int getRequestExpirationSeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        return config != null ? config.getInt("tpa.request-expiration-seconds", 120) : 120;
    }

    public double getRequestCooldownSeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        return config != null ? config.getDouble("tpa.request-cooldown-seconds", 5.0) : 5.0;
    }

    public double getTeleportCooldownSeconds() {
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        return config != null ? config.getDouble("tpa.cooldown-seconds", 30.0) : 30.0;
    }

    /**
     * Checks if a player has disabled incoming TPA requests.
     *
     * @param playerUuid Target player UUID
     * @return true if TPA is disabled
     */
    public boolean isTpaDisabled(UUID playerUuid) {
        if (playerUuid == null) return false;
        Boolean cached = toggleCache.get(playerUuid);
        if (cached != null) {
            return cached;
        }

        // Lazy load from persistent storage
        storageService.loadData("preferences", playerUuid.toString()).thenAccept(optData -> {
            boolean disabled = false;
            if (optData.isPresent()) {
                Object val = optData.get().get("tpa_disabled");
                if (val instanceof Boolean b) {
                    disabled = b;
                }
            }
            toggleCache.put(playerUuid, disabled);
        });

        return false;
    }

    /**
     * Toggles TPA acceptance for a player and asynchronously persists the preference.
     *
     * @param player Target player
     * @return New toggle state (true = disabled, false = enabled)
     */
    public boolean toggleTeleport(Player player) {
        UUID uuid = player.getUniqueId();
        boolean currentlyDisabled = toggleCache.getOrDefault(uuid, false);
        boolean newDisabled = !currentlyDisabled;
        toggleCache.put(uuid, newDisabled);

        Map<String, Object> data = new HashMap<>();
        data.put("tpa_disabled", newDisabled);
        storageService.saveData("preferences", uuid.toString(), data).exceptionally(ex -> {
            logger.severe("Failed to save TPA preference for " + uuid + ": " + ex.getMessage(), ex);
            return null;
        });

        return newDisabled;
    }

    /**
     * Creates and dispatches a new TPA request.
     *
     * @param requester Requesting player
     * @param target    Target player
     * @param type      Request type (TO_PLAYER or HERE)
     * @return TpaResult outcome
     */
    public TpaResult createRequest(Player requester, Player target, TpaType type) {
        Objects.requireNonNull(requester, "requester cannot be null");
        Objects.requireNonNull(target, "target cannot be null");

        if (requester.getUniqueId().equals(target.getUniqueId())) {
            return TpaResult.SELF_REQUEST;
        }

        if (!target.isOnline()) {
            return TpaResult.TARGET_OFFLINE;
        }

        // Request spam cooldown check
        String cooldownCategory = "tpa:request";
        if (plugin.getCooldownService().isOnCooldown(cooldownCategory, requester.getUniqueId())) {
            return TpaResult.REQUEST_COOLDOWN;
        }

        // Target toggle check
        if (isTpaDisabled(target.getUniqueId()) && !plugin.getPermissionService().hasPermission(requester, "serveros.tpa.bypass-toggle")) {
            return TpaResult.TARGET_DISABLED_TPA;
        }

        // Check for existing pending request from requester to target
        List<TpaRequest> outgoing = getOutgoingRequests(requester.getUniqueId());
        for (TpaRequest req : outgoing) {
            if (req.getTargetUuid().equals(target.getUniqueId()) && req.getState() == TpaState.PENDING && !req.isExpired()) {
                return TpaResult.ALREADY_PENDING;
            }
        }

        // Create and register request
        TpaRequest request = TpaRequest.create(
                requester.getUniqueId(),
                requester.getName(),
                target.getUniqueId(),
                target.getName(),
                type,
                getRequestExpirationSeconds()
        );

        requestsById.put(request.getRequestId(), request);
        incomingByTarget.computeIfAbsent(target.getUniqueId(), k -> ConcurrentHashMap.newKeySet()).add(request.getRequestId());
        outgoingByRequester.computeIfAbsent(requester.getUniqueId(), k -> ConcurrentHashMap.newKeySet()).add(request.getRequestId());

        // Set spam cooldown
        plugin.getCooldownService().setCooldownSeconds(cooldownCategory, requester.getUniqueId(), getRequestCooldownSeconds());

        // Notify target and play sound
        TagResolver requesterTag = PlaceholderRegistry.of("player", requester.getName());
        TagResolver expiresTag = PlaceholderRegistry.of("seconds", getRequestExpirationSeconds());

        if (type == TpaType.TO_PLAYER) {
            plugin.getMessageService().send(target, "tpa.request-received-to-player", requesterTag, expiresTag);
        } else {
            plugin.getMessageService().send(target, "tpa.request-received-here", requesterTag, expiresTag);
        }
        playSound(target, "request-received", Sound.ENTITY_EXPERIENCE_ORB_PICKUP);

        // Notify requester
        TagResolver targetTag = PlaceholderRegistry.of("player", target.getName());
        if (type == TpaType.TO_PLAYER) {
            plugin.getMessageService().send(requester, "tpa.request-sent-to-player", targetTag);
        } else {
            plugin.getMessageService().send(requester, "tpa.request-sent-here", targetTag);
        }

        return TpaResult.SUCCESS;
    }

    /**
     * Accepts a pending incoming request.
     *
     * @param target        Target player accepting the request
     * @param requesterUuid Specific requester UUID or null if accepting sole request
     * @return TpaResult outcome
     */
    public TpaResult acceptRequest(Player target, UUID requesterUuid) {
        Objects.requireNonNull(target, "target cannot be null");

        List<TpaRequest> incoming = getIncomingRequests(target.getUniqueId());
        if (incoming.isEmpty()) {
            return TpaResult.NO_PENDING_REQUEST;
        }

        TpaRequest chosen = null;
        if (requesterUuid != null) {
            for (TpaRequest req : incoming) {
                if (req.getRequesterUuid().equals(requesterUuid)) {
                    chosen = req;
                    break;
                }
            }
            if (chosen == null) {
                return TpaResult.NO_PENDING_REQUEST;
            }
        } else {
            if (incoming.size() > 1) {
                return TpaResult.MULTIPLE_REQUESTS;
            }
            chosen = incoming.getFirst();
        }

        if (chosen.isExpired()) {
            cleanupRequest(chosen);
            return TpaResult.REQUEST_EXPIRED;
        }

        // Atomic state transition PENDING -> ACCEPTED
        if (!chosen.transition(TpaState.PENDING, TpaState.ACCEPTED)) {
            return TpaResult.ALREADY_RESOLVED;
        }

        cleanupRequest(chosen);

        Player requester = plugin.getServer().getPlayer(chosen.getRequesterUuid());
        if (requester == null || !requester.isOnline()) {
            plugin.getMessageService().send(target, "general.player-not-found", PlaceholderRegistry.of("target", chosen.getRequesterName()));
            return TpaResult.TARGET_OFFLINE;
        }

        // Play accepted sound to both
        playSound(target, "accepted", Sound.BLOCK_NOTE_BLOCK_BELL);
        playSound(requester, "accepted", Sound.BLOCK_NOTE_BLOCK_BELL);

        plugin.getMessageService().send(target, "tpa.request-accepted-target", PlaceholderRegistry.of("player", requester.getName()));
        plugin.getMessageService().send(requester, "tpa.request-accepted-requester", PlaceholderRegistry.of("player", target.getName()));

        // Start teleport warmup via TpaTeleportService
        teleportService.startTeleportWarmup(chosen, requester, target);
        return TpaResult.SUCCESS;
    }

    /**
     * Denies a pending incoming request.
     *
     * @param target        Target player denying the request
     * @param requesterUuid Specific requester UUID or null if denying sole request
     * @return TpaResult outcome
     */
    public TpaResult denyRequest(Player target, UUID requesterUuid) {
        Objects.requireNonNull(target, "target cannot be null");

        List<TpaRequest> incoming = getIncomingRequests(target.getUniqueId());
        if (incoming.isEmpty()) {
            return TpaResult.NO_PENDING_REQUEST;
        }

        TpaRequest chosen = null;
        if (requesterUuid != null) {
            for (TpaRequest req : incoming) {
                if (req.getRequesterUuid().equals(requesterUuid)) {
                    chosen = req;
                    break;
                }
            }
            if (chosen == null) {
                return TpaResult.NO_PENDING_REQUEST;
            }
        } else {
            if (incoming.size() > 1) {
                return TpaResult.MULTIPLE_REQUESTS;
            }
            chosen = incoming.getFirst();
        }

        if (!chosen.transition(TpaState.PENDING, TpaState.DENIED)) {
            return TpaResult.ALREADY_RESOLVED;
        }

        cleanupRequest(chosen);

        Player requester = plugin.getServer().getPlayer(chosen.getRequesterUuid());
        if (requester != null && requester.isOnline()) {
            playSound(requester, "denied", Sound.ENTITY_VILLAGER_NO);
            plugin.getMessageService().send(requester, "tpa.request-denied-requester", PlaceholderRegistry.of("player", target.getName()));
        }

        plugin.getMessageService().send(target, "tpa.request-denied-target", PlaceholderRegistry.of("player", chosen.getRequesterName()));
        return TpaResult.SUCCESS;
    }

    /**
     * Cancels an outgoing pending request.
     *
     * @param requester  Requesting player
     * @param targetUuid Specific target UUID or null if cancelling sole outgoing request
     * @return TpaResult outcome
     */
    public TpaResult cancelRequest(Player requester, UUID targetUuid) {
        Objects.requireNonNull(requester, "requester cannot be null");

        List<TpaRequest> outgoing = getOutgoingRequests(requester.getUniqueId());
        if (outgoing.isEmpty()) {
            // Also check if requester has an active teleport warmup they want to cancel
            if (teleportService.hasActiveWarmup(requester.getUniqueId())) {
                teleportService.cancelWarmup(requester.getUniqueId(), true);
                return TpaResult.SUCCESS;
            }
            return TpaResult.NO_PENDING_REQUEST;
        }

        TpaRequest chosen = null;
        if (targetUuid != null) {
            for (TpaRequest req : outgoing) {
                if (req.getTargetUuid().equals(targetUuid)) {
                    chosen = req;
                    break;
                }
            }
            if (chosen == null) {
                return TpaResult.NO_PENDING_REQUEST;
            }
        } else {
            if (outgoing.size() > 1) {
                return TpaResult.MULTIPLE_REQUESTS;
            }
            chosen = outgoing.getFirst();
        }

        if (!chosen.transition(TpaState.PENDING, TpaState.CANCELLED)) {
            return TpaResult.ALREADY_RESOLVED;
        }

        cleanupRequest(chosen);

        Player target = plugin.getServer().getPlayer(chosen.getTargetUuid());
        if (target != null && target.isOnline()) {
            plugin.getMessageService().send(target, "tpa.request-cancelled-target", PlaceholderRegistry.of("player", requester.getName()));
        }

        playSound(requester, "cancelled", Sound.UI_BUTTON_CLICK);
        plugin.getMessageService().send(requester, "tpa.request-cancelled-requester", PlaceholderRegistry.of("player", chosen.getTargetName()));
        return TpaResult.SUCCESS;
    }

    /**
     * Returns all active incoming requests for a target player.
     *
     * @param targetUuid Target player UUID
     * @return List of pending unexpired requests
     */
    public List<TpaRequest> getIncomingRequests(UUID targetUuid) {
        Set<UUID> ids = incomingByTarget.get(targetUuid);
        if (ids == null || ids.isEmpty()) return Collections.emptyList();

        List<TpaRequest> list = new ArrayList<>();
        for (UUID id : ids) {
            TpaRequest req = requestsById.get(id);
            if (req != null && req.getState() == TpaState.PENDING && !req.isExpired()) {
                list.add(req);
            }
        }
        return list;
    }

    /**
     * Returns all active outgoing requests from a requester player.
     *
     * @param requesterUuid Requester player UUID
     * @return List of pending unexpired requests
     */
    public List<TpaRequest> getOutgoingRequests(UUID requesterUuid) {
        Set<UUID> ids = outgoingByRequester.get(requesterUuid);
        if (ids == null || ids.isEmpty()) return Collections.emptyList();

        List<TpaRequest> list = new ArrayList<>();
        for (UUID id : ids) {
            TpaRequest req = requestsById.get(id);
            if (req != null && req.getState() == TpaState.PENDING && !req.isExpired()) {
                list.add(req);
            }
        }
        return list;
    }

    /**
     * Centralized atomic cleanup removing a request from all lookup indexes.
     *
     * @param req Request to clean up
     */
    public void cleanupRequest(TpaRequest req) {
        if (req == null) return;
        requestsById.remove(req.getRequestId());

        Set<UUID> incoming = incomingByTarget.get(req.getTargetUuid());
        if (incoming != null) {
            incoming.remove(req.getRequestId());
            if (incoming.isEmpty()) incomingByTarget.remove(req.getTargetUuid());
        }

        Set<UUID> outgoing = outgoingByRequester.get(req.getRequesterUuid());
        if (outgoing != null) {
            outgoing.remove(req.getRequestId());
            if (outgoing.isEmpty()) outgoingByRequester.remove(req.getRequesterUuid());
        }
    }

    private void cleanupExpiredRequests() {
        for (TpaRequest req : requestsById.values()) {
            if (req.isExpired()) {
                if (req.transition(TpaState.PENDING, TpaState.EXPIRED)) {
                    cleanupRequest(req);

                    Player requester = plugin.getServer().getPlayer(req.getRequesterUuid());
                    if (requester != null && requester.isOnline()) {
                        playSound(requester, "expired", Sound.BLOCK_DISPENSER_FAIL);
                        plugin.getMessageService().send(requester, "tpa.request-expired-requester", PlaceholderRegistry.of("player", req.getTargetName()));
                    }

                    Player target = plugin.getServer().getPlayer(req.getTargetUuid());
                    if (target != null && target.isOnline()) {
                        plugin.getMessageService().send(target, "tpa.request-expired-target", PlaceholderRegistry.of("player", req.getRequesterName()));
                    }
                }
            }
        }
    }

    @SuppressWarnings({"deprecation", "removal"})
    private void playSound(Player player, String configKey, Sound defaultSound) {
        if (player == null || !player.isOnline()) return;
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("tpa");
        boolean enabled = config == null || config.getBoolean("tpa.notifications.sounds." + configKey + ".enabled", true);
        if (!enabled) return;

        Sound sound = defaultSound;
        if (config != null) {
            String soundName = config.getString("tpa.notifications.sounds." + configKey + ".sound", defaultSound.name());
            try {
                sound = Sound.valueOf(soundName.toUpperCase(Locale.ROOT));
            } catch (Exception ignored) {
            }
        }

        try {
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (Exception ignored) {
        }
    }

    public void shutdown() {
        if (expirationTask != null) {
            expirationTask.cancel();
        }
        requestsById.clear();
        incomingByTarget.clear();
        outgoingByRequester.clear();
        toggleCache.clear();
    }
}
