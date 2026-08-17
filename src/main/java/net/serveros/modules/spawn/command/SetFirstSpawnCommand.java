package net.serveros.modules.spawn.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.spawn.model.SpawnResult;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;

/**
 * Direct alias command for {@code /setfirstspawn}.
 */
public class SetFirstSpawnCommand extends ServerOSCommand {

    private final SpawnService spawnService;
    private final SpawnAuthorizationService authorizationService;

    public SetFirstSpawnCommand(ServerOSPlugin plugin, SpawnService spawnService, SpawnAuthorizationService authorizationService) {
        super(plugin, "setfirstspawn", "Set the first-join spawn location", "/setfirstspawn", List.of(), "serveros.spawn.set", true);
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (!authorizationService.canSetSpawn(player, SpawnType.FIRST_JOIN)) {
            context.reply("general.no-permission");
            return true;
        }

        spawnService.setFirstJoinSpawn(player, player.getLocation()).thenAccept(res -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (res == SpawnResult.SUCCESS) {
                    context.reply("spawn.set.first-join-success");
                } else {
                    context.reply("spawn.set.failed");
                }
            });
        });

        return true;
    }
}
