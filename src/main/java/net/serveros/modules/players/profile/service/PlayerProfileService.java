package net.serveros.modules.players.profile.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.storage.StorageService;
import net.serveros.core.util.ValidationUtils;
import net.serveros.modules.players.profile.model.PlayerProfile;
import org.bukkit.entity.Player;

import java.net.InetSocketAddress;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service managing player profile persistence, playtime tracking, IP logging, and offline resolution.
 */
public class PlayerProfileService {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    private final Map<UUID, PlayerProfile> cache = new ConcurrentHashMap<>();
    private final Map<String, UUID> usernameIndex = new ConcurrentHashMap<>();
    private final Map<UUID, Long> sessionStarts = new ConcurrentHashMap<>();

    public PlayerProfileService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.logger = new ServerOSLogger("Players:Profile");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Initializes the profile index from stored data files.
     */
    public CompletableFuture<Void> init() {
        return storageService.listKeys("players").thenComposeAsync(keys -> {
            if (keys.isEmpty()) {
                return CompletableFuture.completedFuture(null);
            }

            List<CompletableFuture<Void>> futures = new ArrayList<>();
            for (String key : keys) {
                UUID uuid = ValidationUtils.parseUUID(key);
                if (uuid != null) {
                    futures.add(loadProfile(uuid).thenAccept(opt -> {
                        opt.ifPresent(profile -> usernameIndex.put(profile.username().toLowerCase(Locale.ROOT), profile.uuid()));
                    }));
                }
            }

            @SuppressWarnings("unchecked")
            CompletableFuture<Void>[] array = futures.toArray(new CompletableFuture[0]);
            return CompletableFuture.allOf(array)
                    .thenRun(() -> logger.info("Indexed " + usernameIndex.size() + " player profiles."));
        }, ioExecutor);
    }

    /**
     * Loads a profile asynchronously from cache or storage.
     */
    public CompletableFuture<Optional<PlayerProfile>> loadProfile(UUID uuid) {
        if (uuid == null) return CompletableFuture.completedFuture(Optional.empty());

        PlayerProfile cached = cache.get(uuid);
        if (cached != null) {
            return CompletableFuture.completedFuture(Optional.of(cached));
        }

        return storageService.loadData("players", uuid.toString()).thenApplyAsync(optData -> {
            if (optData.isPresent()) {
                PlayerProfile profile = PlayerProfile.deserialize(optData.get());
                if (profile != null) {
                    cache.put(uuid, profile);
                    usernameIndex.put(profile.username().toLowerCase(Locale.ROOT), uuid);
                    return Optional.of(profile);
                }
            }
            return Optional.empty();
        }, ioExecutor);
    }

    public Optional<PlayerProfile> getCachedProfile(UUID uuid) {
        return Optional.ofNullable(cache.get(uuid));
    }

    public Collection<PlayerProfile> getCachedProfiles() {
        return Collections.unmodifiableCollection(cache.values());
    }

    /**
     * Resolves a target string (exact username, known offline username, or UUID) to a player UUID.
     * Returns Optional.empty() if player has never joined and cannot be verified.
     */
    public CompletableFuture<Optional<UUID>> resolveTargetUuid(String input) {
        if (input == null || input.isBlank()) {
            return CompletableFuture.completedFuture(Optional.empty());
        }

        String trimmed = input.trim();

        // 1. Check if valid UUID string
        UUID parsed = ValidationUtils.parseUUID(trimmed);
        if (parsed != null) {
            return CompletableFuture.completedFuture(Optional.of(parsed));
        }

        // 2. Check online players
        Player online = plugin.getServer().getPlayerExact(trimmed);
        if (online != null) {
            return CompletableFuture.completedFuture(Optional.of(online.getUniqueId()));
        }

        // 3. Check username index (offline known players)
        UUID known = usernameIndex.get(trimmed.toLowerCase(Locale.ROOT));
        if (known != null) {
            return CompletableFuture.completedFuture(Optional.of(known));
        }

        return CompletableFuture.completedFuture(Optional.empty());
    }

    /**
     * Handles player connection: updates IP, username, session timestamp, and persists.
     */
    public CompletableFuture<PlayerProfile> handlePlayerJoin(Player player) {
        UUID uuid = player.getUniqueId();
        String username = player.getName();
        String ip = extractIp(player);

        sessionStarts.put(uuid, System.currentTimeMillis());

        return loadProfile(uuid).thenComposeAsync(opt -> {
            PlayerProfile profile;
            if (opt.isPresent()) {
                profile = opt.get().withSeen(username, ip);
            } else {
                profile = PlayerProfile.createNew(uuid, username, ip);
            }

            cache.put(uuid, profile);
            usernameIndex.put(username.toLowerCase(Locale.ROOT), uuid);

            return storageService.saveData("players", uuid.toString(), profile.serialize())
                    .thenApply(v -> profile);
        }, ioExecutor);
    }

    /**
     * Handles player quit: updates accumulated playtime and persists.
     */
    public CompletableFuture<Void> handlePlayerQuit(Player player) {
        UUID uuid = player.getUniqueId();
        Long start = sessionStarts.remove(uuid);
        long sessionDuration = (start != null) ? System.currentTimeMillis() - start : 0L;

        PlayerProfile profile = cache.get(uuid);
        if (profile == null) {
            return CompletableFuture.completedFuture(null);
        }

        PlayerProfile updated = profile.withPlaytime(sessionDuration);
        cache.put(uuid, updated);

        return storageService.saveData("players", uuid.toString(), updated.serialize());
    }

    public CompletableFuture<Void> updateProfile(PlayerProfile profile) {
        Objects.requireNonNull(profile, "profile cannot be null");
        cache.put(profile.uuid(), profile);
        usernameIndex.put(profile.username().toLowerCase(Locale.ROOT), profile.uuid());
        return storageService.saveData("players", profile.uuid().toString(), profile.serialize());
    }

    private String extractIp(Player player) {
        try {
            InetSocketAddress address = player.getAddress();
            if (address != null && address.getAddress() != null) {
                return address.getAddress().getHostAddress();
            }
        } catch (Exception ignored) {
        }
        return "0.0.0.0";
    }

    public void shutdown() {
        cache.clear();
        usernameIndex.clear();
        sessionStarts.clear();
        ioExecutor.shutdown();
    }
}
