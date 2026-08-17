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
 * Direct command handler for {@code /delspawn [global|firstjoin|world|group <rank>]}.
 */
public class DelSpawnCommand extends ServerOSCommand {

    private final SpawnService spawnService;
    private final SpawnAuthorizationService authorizationService;

    public DelSpawnCommand(ServerOSPlugin plugin, SpawnService spawnService, SpawnAuthorizationService authorizationService) {
        super(plugin, "delspawn", "Delete a configured spawn point", "/delspawn [global|firstjoin|world|group <rank>]", List.of("resetspawn"), "serveros.spawn.reset", false);
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (!authorizationService.canResetSpawn(context.getSender(), SpawnType.GLOBAL)) {
            context.reply("general.no-permission");
            return true;
        }

        String targetType = context.getArg(0, "global").toLowerCase(Locale.ROOT);

        if (targetType.equals("global")) {
            spawnService.resetSpawn(SpawnService.KEY_GLOBAL).thenAccept(res -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (res == SpawnResult.SUCCESS) {
                        context.reply("spawn.reset.global-success");
                    } else {
                        context.reply("spawn.reset.not-found");
                    }
                });
            });
            return true;
        }

        if (targetType.equals("firstjoin") || targetType.equals("first-join")) {
            spawnService.resetSpawn(SpawnService.KEY_FIRST_JOIN).thenAccept(res -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (res == SpawnResult.SUCCESS) {
                        context.reply("spawn.reset.first-join-success");
                    } else {
                        context.reply("spawn.reset.not-found");
                    }
                });
            });
            return true;
        }

        if (targetType.equals("world")) {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            World world = context.getPlayer().getWorld();
            String key = SpawnService.PREFIX_WORLD + world.getUID();
            spawnService.resetSpawn(key).thenAccept(res -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (res == SpawnResult.SUCCESS) {
                        context.reply("spawn.reset.world-success", PlaceholderRegistry.of("world", world.getName()));
                    } else {
                        context.reply("spawn.reset.not-found");
                    }
                });
            });
            return true;
        }

        if (targetType.equals("group") || targetType.equals("rank")) {
            String rankId = context.getArg(1, "");
            if (rankId.isBlank()) {
                context.replyRaw("<red>Please specify a rank ID: /delspawn group <rank></red>");
                return true;
            }
            String key = SpawnService.PREFIX_GROUP + rankId.toLowerCase(Locale.ROOT);
            spawnService.resetSpawn(key).thenAccept(res -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (res == SpawnResult.SUCCESS) {
                        context.reply("spawn.reset.group-success", PlaceholderRegistry.of("group", rankId));
                    } else {
                        context.reply("spawn.reset.not-found");
                    }
                });
            });
            return true;
        }

        context.replyRaw("<yellow>Usage: /delspawn [global|firstjoin|world|group <rank>]</yellow>");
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
