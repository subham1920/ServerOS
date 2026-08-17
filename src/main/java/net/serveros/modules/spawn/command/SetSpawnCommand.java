package net.serveros.modules.spawn.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.spawn.model.SpawnResult;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnService;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Direct command handler for {@code /setspawn [global|firstjoin|world|group <rank>]}.
 */
public class SetSpawnCommand extends ServerOSCommand {

    private final SpawnService spawnService;
    private final SpawnAuthorizationService authorizationService;

    public SetSpawnCommand(ServerOSPlugin plugin, SpawnService spawnService, SpawnAuthorizationService authorizationService) {
        super(plugin, "setspawn", "Set the spawn location", "/setspawn [global|firstjoin|world|group <rank>]", List.of(), "serveros.spawn.set", true);
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();
        String targetType = context.getArg(0, "global").toLowerCase(Locale.ROOT);

        if (!authorizationService.canSetSpawn(player, SpawnType.GLOBAL)) {
            context.reply("general.no-permission");
            return true;
        }

        if (targetType.equals("global")) {
            spawnService.setGlobalSpawn(player, player.getLocation()).thenAccept(res -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (res == SpawnResult.SUCCESS) {
                        context.reply("spawn.set.global-success");
                    } else {
                        context.reply("spawn.set.failed");
                    }
                });
            });
            return true;
        }

        if (targetType.equals("firstjoin") || targetType.equals("first-join")) {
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

        if (targetType.equals("world")) {
            World world = player.getWorld();
            spawnService.setWorldSpawn(player, world, player.getLocation()).thenAccept(res -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (res == SpawnResult.SUCCESS) {
                        context.reply("spawn.set.world-success", PlaceholderRegistry.of("world", world.getName()));
                    } else {
                        context.reply("spawn.set.failed");
                    }
                });
            });
            return true;
        }

        if (targetType.equals("group") || targetType.equals("rank")) {
            String rankId = context.getArg(1, "");
            if (rankId.isBlank()) {
                context.replyRaw("<red>Please specify a rank ID: /setspawn group <rank></red>");
                return true;
            }
            int priority = context.getInt(2, 100);
            spawnService.setGroupSpawn(player, rankId, priority, player.getLocation()).thenAccept(res -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (res == SpawnResult.SUCCESS) {
                        context.reply("spawn.set.group-success", PlaceholderRegistry.of("group", rankId));
                    } else {
                        context.reply("spawn.set.failed");
                    }
                });
            });
            return true;
        }

        context.replyRaw("<yellow>Usage: /setspawn [global|firstjoin|world|group <rank>]</yellow>");
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() == 1) {
            List<String> types = List.of("global", "firstjoin", "world", "group");
            String search = context.getArg(0, "").toLowerCase(Locale.ROOT);
            return types.stream().filter(s -> s.startsWith(search)).toList();
        }
        return Collections.emptyList();
    }
}
