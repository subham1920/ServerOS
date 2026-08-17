package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.utilities.service.TimeService;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;

/**
 * Command managing world time presets and manual tick settings (/time, /day, /night).
 */
public class TimeCommand extends ServerOSCommand {

    private final TimeService timeService;

    public TimeCommand(ServerOSPlugin plugin, TimeService timeService) {
        super(
                plugin,
                "time",
                "Manages world time",
                "/time <set|add|query|day|night> [value] [world]",
                List.of("day", "night"),
                "serveros.utilities.time",
                false
        );
        this.timeService = Objects.requireNonNull(timeService, "timeService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String label = context.getLabel().toLowerCase();
        String[] args = context.getArgs();

        World world = resolveWorld(context, args);
        if (world == null) {
            context.replyRaw("<red>Could not resolve world. If running from console, specify a valid world name.</red>");
            return true;
        }

        // Direct aliases: /day and /night
        if (label.equals("day")) {
            timeService.setTime(world, TimeService.TimePreset.DAY.getTicks());
            context.replyRaw("<green>Set time to <yellow>Day</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>");
            return true;
        } else if (label.equals("night")) {
            timeService.setTime(world, TimeService.TimePreset.NIGHT.getTicks());
            context.replyRaw("<green>Set time to <yellow>Night</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>");
            return true;
        }

        if (args.length == 0) {
            context.replyRaw("<gray>Usage: <white>/time <set|add|query> <value> [world]</white></gray>");
            context.replyRaw("<gray>Presets: <yellow>day, noon, afternoon, sunset, night, midnight, sunrise</yellow></gray>");
            return true;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "day" -> {
                timeService.setTime(world, TimeService.TimePreset.DAY.getTicks());
                context.replyRaw("<green>Set time to <yellow>Day</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>");
            }
            case "night" -> {
                timeService.setTime(world, TimeService.TimePreset.NIGHT.getTicks());
                context.replyRaw("<green>Set time to <yellow>Night</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>");
            }
            case "query" -> {
                long currentTicks = timeService.getTime(world);
                context.replyRaw("<gray>Current time in world <yellow>" + world.getName() + "</yellow>: <white>" + currentTicks + " ticks</white>.</gray>");
            }
            case "set" -> {
                if (args.length < 2) {
                    context.replyRaw("<red>Please specify a time preset or tick value (0-24000).</red>");
                    return true;
                }
                TimeService.TimePreset preset = TimeService.TimePreset.fromString(args[1]);
                long ticks;
                if (preset != null) {
                    ticks = preset.getTicks();
                } else {
                    try {
                        ticks = Long.parseLong(args[1]);
                    } catch (NumberFormatException e) {
                        context.replyRaw("<red>Invalid time value. Enter a numeric tick value or valid preset (day, night, noon, etc.).</red>");
                        return true;
                    }
                }
                timeService.setTime(world, ticks);
                context.replyRaw("<green>Set time to <yellow>" + ticks + " ticks</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>");
            }
            case "add" -> {
                if (args.length < 2) {
                    context.replyRaw("<red>Please specify ticks to add.</red>");
                    return true;
                }
                try {
                    long delta = Long.parseLong(args[1]);
                    timeService.addTime(world, delta);
                    context.replyRaw("<green>Added <yellow>" + delta + " ticks</yellow> to world <yellow>" + world.getName() + "</yellow>.</green>");
                } catch (NumberFormatException e) {
                    context.replyRaw("<red>Invalid delta value. Enter an integer number of ticks.</red>");
                }
            }
            default -> context.replyRaw("<red>Unknown subcommand. Use /time set, add, query, day, or night.</red>");
        }

        return true;
    }

    private World resolveWorld(CommandContext context, String[] args) {
        if (args.length >= 3 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("add"))) {
            World w = plugin.getServer().getWorld(args[2]);
            if (w != null) return w;
        } else if (args.length >= 2 && args[0].equalsIgnoreCase("query")) {
            World w = plugin.getServer().getWorld(args[1]);
            if (w != null) return w;
        } else if (args.length >= 1 && (context.getLabel().equalsIgnoreCase("day") || context.getLabel().equalsIgnoreCase("night"))) {
            World w = plugin.getServer().getWorld(args[0]);
            if (w != null) return w;
        }

        if (context.isPlayer()) {
            return context.getPlayer().getWorld();
        }
        return plugin.getServer().getWorlds().isEmpty() ? null : plugin.getServer().getWorlds().get(0);
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        String[] args = context.getArgs();
        if (args.length == 1) {
            return List.of("set", "add", "query", "day", "night", "noon", "midnight");
        } else if (args.length == 2 && args[0].equalsIgnoreCase("set")) {
            return List.of("day", "night", "noon", "afternoon", "sunset", "midnight", "sunrise", "0", "6000", "12000", "18000");
        } else if (args.length == 3) {
            return plugin.getServer().getWorlds().stream().map(World::getName).toList();
        }
        return List.of();
    }
}
