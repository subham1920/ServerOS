package net.serveros.modules.ranks.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.storage.StorageService;
import net.serveros.modules.ranks.model.RankAuditRecord;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Service managing persistent audit logging for rank and permission alterations.
 */
public class RankAuditService {

    private final ServerOSPlugin plugin;
    private final StorageService storageService;
    private final ExecutorService ioExecutor = Executors.newVirtualThreadPerTaskExecutor();

    public RankAuditService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.storageService = plugin.getStorageService();
    }

    public CompletableFuture<Void> log(CommandSender actor, String targetId, String action, String oldValue, String newValue) {
        String actorUuid = "CONSOLE";
        String actorName = "Console";
        if (actor instanceof Player p) {
            actorUuid = p.getUniqueId().toString();
            actorName = p.getName();
        }

        UUID recordId = UUID.randomUUID();
        long now = System.currentTimeMillis();
        RankAuditRecord record = new RankAuditRecord(recordId, actorUuid, actorName, targetId, action, oldValue, newValue, now);

        String key = now + "-" + recordId.toString().substring(0, 8);
        return storageService.saveData("rank-audit", key, record.serialize());
    }

    public void shutdown() {
        ioExecutor.shutdown();
    }
}
