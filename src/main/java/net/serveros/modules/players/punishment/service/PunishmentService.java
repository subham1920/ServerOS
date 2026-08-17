package net.serveros.modules.players.punishment.service;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.logging.ServerOSLogger;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.storage.StorageService;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.players.authority.StaffAuthorityService;
import net.serveros.modules.players.punishment.model.ModerationResult;
import net.serveros.modules.players.punishment.model.Punishment;
import net.serveros.modules.players.punishment.model.PunishmentType;
import org.bukkit.command.CommandSender;
import org.bukkit.command.ConsoleCommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Service managing player punishments, active restrictions cache, asynchronous ordered persistence,
 * and automated warning threshold escalation.
 */
public class PunishmentService {

    private static final Pattern DURATION_PATTERN = Pattern.compile("^(\\d+)([smhdwy]|mo)$", Pattern.CASE_INSENSITIVE);

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final StaffAuthorityService authorityService;
    private final ServerOSLogger logger;
    private final ExecutorService ioExecutor;

    private final Set<UUID> activeBans = ConcurrentHashMap.newKeySet();
    private final Set<UUID> activeMutes = ConcurrentHashMap.newKeySet();
    private final Set<UUID> activeFreezes = ConcurrentHashMap.newKeySet();

    private final Map<UUID, List<Punishment>> punishmentCache = new ConcurrentHashMap<>();
    private final Map<UUID, CompletableFuture<Void>> mutationPipelines = new ConcurrentHashMap<>();

    public PunishmentService(ServerOSPlugin plugin, StaffAuthorityService authorityService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
        this.authorityService = Objects.requireNonNull(authorityService, "authorityService cannot be null");
        this.logger = new ServerOSLogger("Players:Punishments");
        this.ioExecutor = Executors.newVirtualThreadPerTaskExecutor();
    }

    /**
     * Parses human-readable duration strings (e.g. 15m, 2h, 1d, 7d, perm) into millisecond durations.
     * Returns -1 for permanent, or 0 if unparseable/invalid.
     */
    public long parseDuration(String input) {
        if (input == null || input.isBlank()) {
            return 0L;
        }

        String trimmed = input.trim().toLowerCase(Locale.ROOT);
        if (trimmed.equals("perm") || trimmed.equals("permanent") || trimmed.equals("p") || trimmed.equals("-1") || trimmed.equals("forever")) {
            return -1L;
        }

        Matcher matcher = DURATION_PATTERN.matcher(trimmed);
        if (!matcher.matches()) {
            return 0L;
        }

        try {
            long count = Long.parseLong(matcher.group(1));
            String unit = matcher.group(2).toLowerCase(Locale.ROOT);

            return switch (unit) {
                case "s" -> count * 1000L;
                case "m" -> count * 60 * 1000L;
                case "h" -> count * 60 * 60 * 1000L;
                case "d" -> count * 24 * 60 * 60 * 1000L;
                case "w" -> count * 7 * 24 * 60 * 60 * 1000L;
                case "mo" -> count * 30 * 24 * 60 * 60 * 1000L;
                case "y" -> count * 365 * 24 * 60 * 60 * 1000L;
                default -> 0L;
            };
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * Loads all historical and active punishments for a player from storage or cache.
     */
    public CompletableFuture<List<Punishment>> loadPunishments(UUID targetUuid) {
        if (targetUuid == null) {
            return CompletableFuture.completedFuture(Collections.emptyList());
        }

        List<Punishment> cached = punishmentCache.get(targetUuid);
        if (cached != null) {
            evaluateActivePunishments(targetUuid, cached);
            return CompletableFuture.completedFuture(new ArrayList<>(cached));
        }

        return storageService.loadData("punishments", targetUuid.toString()).thenApplyAsync(optData -> {
            List<Punishment> list = new ArrayList<>();
            if (optData.isPresent()) {
                Map<String, Object> data = optData.get();
                Object raw = data.get("punishments");
                if (raw instanceof Map<?, ?> map) {
                    for (Object entryVal : map.values()) {
                        if (entryVal instanceof Map<?, ?> itemMap) {
                            @SuppressWarnings("unchecked")
                            Punishment p = Punishment.deserialize((Map<String, Object>) itemMap);
                            if (p != null) {
                                list.add(p);
                            }
                        }
                    }
                }
            }

            list.sort(Comparator.comparingLong(Punishment::issuedAt).reversed());
            punishmentCache.put(targetUuid, list);
            evaluateActivePunishments(targetUuid, list);
            return new ArrayList<>(list);
        }, ioExecutor);
    }

    /**
     * Evaluates active restrictive punishments from a list of records and updates in-memory active sets.
     */
    public void evaluateActivePunishments(UUID targetUuid, List<Punishment> list) {
        boolean hasBan = false;
        boolean hasMute = false;
        boolean hasFreeze = false;

        for (Punishment p : list) {
            if (p.isEffective()) {
                if (p.type() == PunishmentType.BAN || p.type() == PunishmentType.TEMP_BAN) {
                    hasBan = true;
                } else if (p.type() == PunishmentType.MUTE || p.type() == PunishmentType.TEMP_MUTE) {
                    hasMute = true;
                } else if (p.type() == PunishmentType.FREEZE) {
                    hasFreeze = true;
                }
            }
        }

        if (hasBan) activeBans.add(targetUuid); else activeBans.remove(targetUuid);
        if (hasMute) activeMutes.add(targetUuid); else activeMutes.remove(targetUuid);
        if (hasFreeze) activeFreezes.add(targetUuid); else activeFreezes.remove(targetUuid);
    }

    public boolean isBanned(UUID targetUuid) {
        return activeBans.contains(targetUuid);
    }

    public boolean isMuted(UUID targetUuid) {
        return activeMutes.contains(targetUuid);
    }

    public boolean isFrozen(UUID targetUuid) {
        return activeFreezes.contains(targetUuid);
    }

    public Optional<Punishment> getActiveBan(UUID targetUuid) {
        List<Punishment> list = punishmentCache.get(targetUuid);
        if (list == null) return Optional.empty();
        return list.stream()
                .filter(p -> (p.type() == PunishmentType.BAN || p.type() == PunishmentType.TEMP_BAN) && p.isEffective())
                .findFirst();
    }

    public Optional<Punishment> getActiveMute(UUID targetUuid) {
        List<Punishment> list = punishmentCache.get(targetUuid);
        if (list == null) return Optional.empty();
        return list.stream()
                .filter(p -> (p.type() == PunishmentType.MUTE || p.type() == PunishmentType.TEMP_MUTE) && p.isEffective())
                .findFirst();
    }

    public Optional<Punishment> getActiveFreeze(UUID targetUuid) {
        List<Punishment> list = punishmentCache.get(targetUuid);
        if (list == null) return Optional.empty();
        return list.stream()
                .filter(p -> p.type() == PunishmentType.FREEZE && p.isEffective())
                .findFirst();
    }

    public int getActiveWarningCount(UUID targetUuid) {
        List<Punishment> list = punishmentCache.get(targetUuid);
        if (list == null) return 0;
        return (int) list.stream()
                .filter(p -> p.type() == PunishmentType.WARN && p.active())
                .count();
    }

    /**
     * Executes a punishment against a target player with staff authority check and ordered async persistence.
     */
    public CompletableFuture<ModerationResult> punish(
            CommandSender actor,
            UUID targetUuid,
            String targetName,
            PunishmentType type,
            String reason,
            long durationMillis
    ) {
        if (targetUuid == null) {
            return CompletableFuture.completedFuture(ModerationResult.PLAYER_NOT_FOUND);
        }

        if (actor != null && !authorityService.canPunish(actor, targetUuid)) {
            return CompletableFuture.completedFuture(ModerationResult.INSUFFICIENT_AUTHORITY);
        }

        UUID actorUuid = (actor instanceof Player p) ? p.getUniqueId() : new UUID(0L, 0L);
        String actorName = (actor != null) ? actor.getName() : "Console";

        Punishment punishment = Punishment.create(targetUuid, targetName, actorUuid, actorName, type, reason, durationMillis);

        CompletableFuture<ModerationResult> resultFuture = new CompletableFuture<>();

        mutationPipelines.compute(targetUuid, (uuid, prev) -> {
            CompletableFuture<Void> base = (prev == null) ? CompletableFuture.completedFuture(null) : prev;
            return base.thenComposeAsync(v -> loadPunishments(targetUuid).thenComposeAsync(currentList -> {
                currentList.add(0, punishment);
                punishmentCache.put(targetUuid, currentList);
                evaluateActivePunishments(targetUuid, currentList);

                // Online actions (kick on ban/kick)
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    Player online = plugin.getServer().getPlayer(targetUuid);
                    if (online != null && online.isOnline()) {
                        if (type == PunishmentType.KICK) {
                            online.kick(buildKickMessage(punishment));
                        } else if (type == PunishmentType.BAN || type == PunishmentType.TEMP_BAN) {
                            online.kick(buildBanMessage(punishment));
                        }
                    }
                });

                // Check warning threshold escalation
                if (type == PunishmentType.WARN) {
                    checkWarningThreshold(targetUuid, targetName, currentList);
                }

                Map<String, Object> serialized = serializePunishments(currentList);
                return storageService.saveData("punishments", targetUuid.toString(), serialized)
                        .thenRun(() -> resultFuture.complete(ModerationResult.SUCCESS))
                        .exceptionally(ex -> {
                            logger.severe("Failed to persist punishment for " + targetUuid + ": " + ex.getMessage(), ex);
                            resultFuture.complete(ModerationResult.STORAGE_ERROR);
                            return null;
                        });
            }, ioExecutor), ioExecutor);
        });

        return resultFuture;
    }

    /**
     * Revokes an active restrictive punishment (Ban, Mute, Freeze) for a player.
     */
    public CompletableFuture<ModerationResult> revokePunishment(
            CommandSender actor,
            UUID targetUuid,
            PunishmentType type,
            String revokeReason
    ) {
        if (targetUuid == null) {
            return CompletableFuture.completedFuture(ModerationResult.PLAYER_NOT_FOUND);
        }

        UUID staffUuid = (actor instanceof Player p) ? p.getUniqueId() : new UUID(0L, 0L);
        CompletableFuture<ModerationResult> resultFuture = new CompletableFuture<>();

        mutationPipelines.compute(targetUuid, (uuid, prev) -> {
            CompletableFuture<Void> base = (prev == null) ? CompletableFuture.completedFuture(null) : prev;
            return base.thenComposeAsync(v -> loadPunishments(targetUuid).thenComposeAsync(currentList -> {
                boolean modified = false;

                for (int i = 0; i < currentList.size(); i++) {
                    Punishment p = currentList.get(i);
                    boolean match = (type == PunishmentType.BAN && (p.type() == PunishmentType.BAN || p.type() == PunishmentType.TEMP_BAN)) ||
                            (type == PunishmentType.MUTE && (p.type() == PunishmentType.MUTE || p.type() == PunishmentType.TEMP_MUTE)) ||
                            (type == PunishmentType.FREEZE && p.type() == PunishmentType.FREEZE);

                    if (match && p.isEffective()) {
                        currentList.set(i, p.withRevoked(staffUuid, revokeReason));
                        modified = true;
                    }
                }

                if (!modified) {
                    resultFuture.complete(ModerationResult.NOT_PUNISHED);
                    return CompletableFuture.completedFuture(null);
                }

                punishmentCache.put(targetUuid, currentList);
                evaluateActivePunishments(targetUuid, currentList);

                Map<String, Object> serialized = serializePunishments(currentList);
                return storageService.saveData("punishments", targetUuid.toString(), serialized)
                        .thenRun(() -> resultFuture.complete(ModerationResult.SUCCESS))
                        .exceptionally(ex -> {
                            logger.severe("Failed to revoke punishment for " + targetUuid + ": " + ex.getMessage(), ex);
                            resultFuture.complete(ModerationResult.STORAGE_ERROR);
                            return null;
                        });
            }, ioExecutor), ioExecutor);
        });

        return resultFuture;
    }

    private void checkWarningThreshold(UUID targetUuid, String targetName, List<Punishment> currentList) {
        int activeWarnings = (int) currentList.stream()
                .filter(p -> p.type() == PunishmentType.WARN && p.active())
                .count();

        ConfigFile config = plugin.getConfigurationService().getModuleConfig("player-management");
        if (config == null || !config.getBoolean("player-management.warnings.auto-punish.enabled", true)) {
            return;
        }

        String path = "player-management.warnings.auto-punish.thresholds." + activeWarnings;
        String actionStr = config.getString(path + ".action", null);
        if (actionStr == null) return;

        try {
            PunishmentType autoType = PunishmentType.valueOf(actionStr.toUpperCase(Locale.ROOT));
            String durationStr = config.getString(path + ".duration", "1h");
            String reason = config.getString(path + ".reason", "Exceeded warning threshold (" + activeWarnings + ")");
            long duration = parseDuration(durationStr);

            logger.info("Triggering automatic warning threshold (" + activeWarnings + ") for " + targetName + ": " + autoType);
            punish(plugin.getServer().getConsoleSender(), targetUuid, targetName, autoType, reason, duration);
        } catch (Exception e) {
            logger.warning("Invalid auto-punish threshold configuration: " + path + ": " + e.getMessage());
        }
    }

    public Component buildKickMessage(Punishment p) {
        return plugin.getMessageService().parseRaw(
                "<red><bold>YOU HAVE BEEN KICKED</bold></red>\n\n" +
                        "<gray>Reason: <white>" + p.reason() + "</white></gray>\n" +
                        "<gray>Kicked by: <gold>" + p.actorName() + "</gold></gray>"
        );
    }

    public Component buildBanMessage(Punishment p) {
        String expireText = p.isPermanent() ? "<red>Never (Permanent)</red>" :
                "<gold>" + TextUtils.formatDuration(p.expiresAt() - System.currentTimeMillis()) + "</gold>";

        return plugin.getMessageService().parseRaw(
                "<red><bold>YOU ARE BANNED FROM THIS SERVER</bold></red>\n\n" +
                        "<gray>Reason: <white>" + p.reason() + "</white></gray>\n" +
                        "<gray>Banned by: <gold>" + p.actorName() + "</gold></gray>\n" +
                        "<gray>Expires in: " + expireText + "</gray>"
        );
    }

    private Map<String, Object> serializePunishments(List<Punishment> list) {
        Map<String, Object> root = new HashMap<>();
        Map<String, Object> map = new HashMap<>();
        for (Punishment p : list) {
            map.put(p.punishmentId().toString(), p.serialize());
        }
        root.put("punishments", map);
        return root;
    }

    public void shutdown() {
        activeBans.clear();
        activeMutes.clear();
        activeFreezes.clear();
        punishmentCache.clear();
        mutationPipelines.clear();
        ioExecutor.shutdown();
    }
}
