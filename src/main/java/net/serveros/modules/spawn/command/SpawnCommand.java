package net.serveros.modules.spawn.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.spawn.gui.SpawnInfoGui;
import net.serveros.modules.spawn.gui.SpawnSettingsGui;
import net.serveros.modules.spawn.model.SpawnResult;
import net.serveros.modules.spawn.model.SpawnRoutingMode;
import net.serveros.modules.spawn.model.SpawnType;
import net.serveros.modules.spawn.service.SpawnAuthorizationService;
import net.serveros.modules.spawn.service.SpawnService;
import net.serveros.modules.spawn.service.SpawnTeleportService;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Command handler for {@code /spawn [subcommands]}.
 */
public class SpawnCommand extends ServerOSCommand {

    private final SpawnService spawnService;
    private final SpawnTeleportService teleportService;
    private final SpawnAuthorizationService authorizationService;
    private final SpawnSettingsGui settingsGui;
    private final SpawnInfoGui infoGui;

    public SpawnCommand(
            ServerOSPlugin plugin,
            SpawnService spawnService,
            SpawnTeleportService teleportService,
            SpawnAuthorizationService authorizationService,
            SpawnSettingsGui settingsGui,
            SpawnInfoGui infoGui
    ) {
        super(plugin, "spawn", "Teleport to spawn or manage server spawn points", "/spawn [info|gui|reload|set|reset]", List.of(), "serveros.spawn.use", false);
        this.spawnService = Objects.requireNonNull(spawnService, "spawnService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.authorizationService = Objects.requireNonNull(authorizationService, "authorizationService cannot be null");
        this.settingsGui = Objects.requireNonNull(settingsGui, "settingsGui cannot be null");
        this.infoGui = Objects.requireNonNull(infoGui, "infoGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        // 1. /spawn -> Direct Teleport
        if (context.getArgCount() == 0) {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            Player player = context.getPlayer();
            var resolved = spawnService.resolveSpawn(player, null, false);
            if (!resolved.isTeleportable()) {
                context.reply(resolved.safetyStatus().getMessageKey(),
                        PlaceholderRegistry.of("world", player.getWorld().getName()),
                        PlaceholderRegistry.of("spawn", "Spawn")
                );
                return true;
            }
            teleportService.startTeleport(player, resolved.location(), resolved.type(), resolved.type().name() + " Spawn");
            return true;
        }

        String sub = context.getArg(0, "").toLowerCase(Locale.ROOT);

        // 2. /spawn info -> Open Info GUI or text
        if (sub.equals("info")) {
            if (!authorizationService.canViewInfo(context.getSender())) {
                context.reply("general.no-permission");
                return true;
            }
            if (context.isPlayer()) {
                infoGui.open(context.getPlayer());
            } else {
                var globalSpawn = spawnService.getGlobalSpawn();
                if (globalSpawn.isPresent()) {
                    var p = globalSpawn.get();
                    context.replyRaw("<gold>=== ServerOS Global Spawn ===</gold>");
                    context.replyRaw("<gray>World: <white>" + p.worldName() + "</white></gray>");
                    context.replyRaw(String.format("<gray>Coords: <white>%.1f, %.1f, %.1f</white></gray>", p.x(), p.y(), p.z()));
                } else {
                    context.replyRaw("<yellow>Global spawn is not currently configured.</yellow>");
                }
            }
            return true;
        }

        // 3. /spawn gui -> Open Administrative GUI
        if (sub.equals("gui") || sub.equals("admin")) {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            if (!authorizationService.canAdmin(context.getPlayer())) {
                context.reply("general.no-permission");
                return true;
            }
            settingsGui.open(context.getPlayer());
            return true;
        }

        // 4. /spawn reload -> Hot reload
        if (sub.equals("reload")) {
            if (!authorizationService.canAdmin(context.getSender())) {
                context.reply("general.no-permission");
                return true;
            }
            var config = plugin.getConfigurationService().getModuleConfig("spawn");
            if (config != null) config.reload();
            spawnService.invalidateCache();
            context.reply("spawn.reload.success");
            return true;
        }

        // 5. /spawn set [global|firstjoin|world|group <rank>]
        if (sub.equals("set")) {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            Player player = context.getPlayer();
            String targetType = context.getArg(1, "global").toLowerCase(Locale.ROOT);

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
                String rankId = context.getArg(2, "");
                if (rankId.isBlank()) {
                    context.replyRaw("<red>Please specify a rank ID: /spawn set group <rank></red>");
                    return true;
                }
                int priority = context.getInt(3, 100);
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

            context.replyRaw("<yellow>Usage: /spawn set [global|firstjoin|world|group <rank>]</yellow>");
            return true;
        }

        // 6. /spawn reset [global|firstjoin|world|group <rank>]
        if (sub.equals("reset") || sub.equals("del") || sub.equals("delete")) {
            if (!authorizationService.canResetSpawn(context.getSender(), SpawnType.GLOBAL)) {
                context.reply("general.no-permission");
                return true;
            }

            String targetType = context.getArg(1, "global").toLowerCase(Locale.ROOT);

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
                String rankId = context.getArg(2, "");
                if (rankId.isBlank()) {
                    context.replyRaw("<red>Please specify a rank ID: /spawn reset group <rank></red>");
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

            context.replyRaw("<yellow>Usage: /spawn reset [global|firstjoin|world|group <rank>]</yellow>");
            return true;
        }

        context.replyRaw("<yellow>Usage: /spawn [info|gui|reload|set|reset]</yellow>");
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() == 1) {
            List<String> list = new ArrayList<>();
            list.add("info");
            if (authorizationService.canAdmin(context.getSender())) {
                list.add("gui");
                list.add("reload");
                list.add("set");
                list.add("reset");
            }
            String search = context.getArg(0, "").toLowerCase(Locale.ROOT);
            return list.stream().filter(s -> s.startsWith(search)).toList();
        }

        if (context.getArgCount() == 2) {
            String sub = context.getArg(0, "").toLowerCase(Locale.ROOT);
            if (sub.equals("set") || sub.equals("reset")) {
                List<String> types = List.of("global", "firstjoin", "world", "group");
                String search = context.getArg(1, "").toLowerCase(Locale.ROOT);
                return types.stream().filter(s -> s.startsWith(search)).toList();
            }
        }

        return Collections.emptyList();
    }
}
