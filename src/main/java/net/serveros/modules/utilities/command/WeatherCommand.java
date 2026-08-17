package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.utilities.service.WeatherService;
import org.bukkit.World;

import java.util.List;
import java.util.Objects;

/**
 * Command managing world weather conditions (/weather, /sun, /rain, /storm).
 */
public class WeatherCommand extends ServerOSCommand {

    private final WeatherService weatherService;

    public WeatherCommand(ServerOSPlugin plugin, WeatherService weatherService) {
        super(
                plugin,
                "weather",
                "Manages world weather conditions",
                "/weather <clear|rain|storm> [durationSeconds] [world]",
                List.of("sun", "rain", "storm"),
                "serveros.utilities.weather",
                false
        );
        this.weatherService = Objects.requireNonNull(weatherService, "weatherService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String label = context.getLabel().toLowerCase();
        String[] args = context.getArgs();

        WeatherService.WeatherType type;
        int duration = 600; // 10 minutes default
        World world;

        if (label.equals("sun")) {
            type = WeatherService.WeatherType.CLEAR;
            duration = parseDuration(args, 0, 600);
            world = resolveWorld(context, args, 1);
        } else if (label.equals("rain")) {
            type = WeatherService.WeatherType.RAIN;
            duration = parseDuration(args, 0, 600);
            world = resolveWorld(context, args, 1);
        } else if (label.equals("storm")) {
            type = WeatherService.WeatherType.STORM;
            duration = parseDuration(args, 0, 600);
            world = resolveWorld(context, args, 1);
        } else {
            if (args.length == 0) {
                context.replyRaw("<gray>Usage: <white>/weather <clear|rain|storm> [duration] [world]</white></gray>");
                return true;
            }
            type = WeatherService.WeatherType.fromString(args[0]);
            if (type == null) {
                context.replyRaw("<red>Invalid weather condition. Choose: clear, rain, or storm.</red>");
                return true;
            }
            duration = parseDuration(args, 1, 600);
            world = resolveWorld(context, args, 2);
        }

        if (world == null) {
            context.replyRaw("<red>Could not resolve world. If running from console, specify a valid world name.</red>");
            return true;
        }

        weatherService.setWeather(world, type, duration);
        context.replyRaw("<green>Set weather to <yellow>" + type.getDisplayName() + "</yellow> for <yellow>" + duration + "s</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>");
        return true;
    }

    private int parseDuration(String[] args, int index, int fallback) {
        if (args.length > index) {
            try {
                return Integer.parseInt(args[index]);
            } catch (NumberFormatException ignored) {}
        }
        return fallback;
    }

    private World resolveWorld(CommandContext context, String[] args, int index) {
        if (args.length > index) {
            World w = plugin.getServer().getWorld(args[index]);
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
        if (args.length == 1 && context.getLabel().equalsIgnoreCase("weather")) {
            return List.of("clear", "rain", "storm", "sun");
        } else if (args.length == 2 && context.getLabel().equalsIgnoreCase("weather")) {
            return List.of("60", "300", "600", "1200", "1800");
        } else if (args.length == 3 && context.getLabel().equalsIgnoreCase("weather")) {
            return plugin.getServer().getWorlds().stream().map(World::getName).toList();
        }
        return List.of();
    }
}
