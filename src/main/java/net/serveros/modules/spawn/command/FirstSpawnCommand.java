package net.serveros.modules.spawn.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.spawn.model.SpawnPoint;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnService;
import net.serveros.modules.spawn.service.SpawnTeleportService;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Command handler for {@code /firstspawn} allowing direct teleport to the configured first-join spawn.
 */
public class FirstSpawnCommand extends ServerOSCommand {

    private final SpawnService spawnService;
    private final SpawnTeleportService teleportService;

    public FirstSpawnCommand(ServerOSPlugin plugin, SpawnService spawnService, SpawnTeleportService teleportService) {
        super(plugin, "firstspawn", "Teleport to the first-join spawn point", "/firstspawn", List.of(), "serveros.spawn.use", true);
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();
        Optional<SpawnPoint> opt = spawnService.getFirstJoinSpawn();

        if (opt.isEmpty()) {
            context.replyRaw("<yellow>First-join spawn is not configured.</yellow>");
            return true;
        }

        Location loc = opt.get().toLocation(plugin.getServer());
        if (loc == null) {
            context.reply("spawn.teleport.world-unavailable");
            return true;
        }

        teleportService.startTeleport(player, loc, SpawnType.FIRST_JOIN, "First-Join Spawn");
        return true;
    }
}
