package net.serveros.modules.players.freeze.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.punishment.model.ModerationResult;
import net.serveros.modules.players.punishment.model.PunishmentType;
import net.serveros.modules.players.punishment.service.PunishmentService;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Service managing real-time freeze state and interaction locking for players.
 */
public class PlayerFreezeService {

    private final ServerOSPlugin plugin;
    private final PunishmentService punishmentService;

    public PlayerFreezeService(ServerOSPlugin plugin, PunishmentService punishmentService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.punishmentService = Objects.requireNonNull(punishmentService, "punishmentService cannot be null");
    }

    public boolean isFrozen(UUID uuid) {
        return punishmentService.isFrozen(uuid);
    }

    public boolean isFrozen(Player player) {
        return player != null && isFrozen(player.getUniqueId());
    }

    public CompletableFuture<ModerationResult> freeze(CommandSender actor, Player target, String reason) {
        if (target == null) {
            return CompletableFuture.completedFuture(ModerationResult.PLAYER_NOT_FOUND);
        }

        return punishmentService.punish(
                actor,
                target.getUniqueId(),
                target.getName(),
                PunishmentType.FREEZE,
                reason != null ? reason : "Staff investigation",
                -1L
        ).thenApply(res -> {
            if (res == ModerationResult.SUCCESS) {
                plugin.getMessageService().send(target, "players.freeze.target-notice");
            }
            return res;
        });
    }

    public CompletableFuture<ModerationResult> unfreeze(CommandSender actor, Player target, String reason) {
        if (target == null) {
            return CompletableFuture.completedFuture(ModerationResult.PLAYER_NOT_FOUND);
        }

        return punishmentService.revokePunishment(
                actor,
                target.getUniqueId(),
                PunishmentType.FREEZE,
                reason != null ? reason : "Unfrozen by staff"
        ).thenApply(res -> {
            if (res == ModerationResult.SUCCESS) {
                plugin.getMessageService().send(target, "players.freeze.unfrozen-notice");
            }
            return res;
        });
    }
}
