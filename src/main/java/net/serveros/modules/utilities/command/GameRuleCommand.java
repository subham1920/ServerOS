package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.utilities.gui.GamerulesGui;
import net.serveros.modules.utilities.model.TypedGameRule;
import net.serveros.modules.utilities.service.GameRuleService;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Command managing and querying typed Paper/Bukkit GameRules (/gamerule).
 */
public class GameRuleCommand extends ServerOSCommand {

    private final GameRuleService gameRuleService;
    private final GamerulesGui gamerulesGui;

    public GameRuleCommand(ServerOSPlugin plugin, GameRuleService gameRuleService, GamerulesGui gamerulesGui) {
        super(
                plugin,
                "gamerule",
                "Queries or modifies typed server gamerules",
                "/gamerule [rule] [value] [world]",
                List.of("gr"),
                "serveros.utilities.gamerule",
                false
        );
        this.gameRuleService = Objects.requireNonNull(gameRuleService, "gameRuleService cannot be null");
        this.gamerulesGui = Objects.requireNonNull(gamerulesGui, "gamerulesGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String[] args = context.getArgs();

        if (args.length == 0) {
            if (context.isPlayer()) {
                Player player = context.getPlayer();
                gamerulesGui.open(player, player.getWorld(), 0);
            } else {
                context.replyRaw("<gray>Usage: <white>/gamerule <rule> [value] [world]</white></gray>");
            }
            return true;
        }

        String ruleName = args[0];
        Optional<TypedGameRule<?>> optRule = gameRuleService.getRule(ruleName);
        if (optRule.isEmpty()) {
            context.replyRaw("<red>Unknown or unsupported gamerule: '" + ruleName + "'.</red>");
            return true;
        }

        TypedGameRule<?> rule = optRule.get();
        World world = resolveWorld(context, args, 2);
        if (world == null) {
            context.replyRaw("<red>Could not resolve world. Specify a valid world name as the 3rd argument.</red>");
            return true;
        }

        if (args.length == 1) {
            Object val = gameRuleService.getValue(world, rule);
            context.replyRaw("<gray>Gamerule <yellow>" + rule.name() + "</yellow> in world <yellow>" + world.getName() + "</yellow> is currently <white><bold>" + val + "</bold></white>.</gray>");
            return true;
        }

        String rawVal = args[1];
        if (rule.isBoolean()) {
            boolean boolVal;
            if (rawVal.equalsIgnoreCase("true") || rawVal.equalsIgnoreCase("yes") || rawVal.equalsIgnoreCase("1") || rawVal.equalsIgnoreCase("on")) {
                boolVal = true;
            } else if (rawVal.equalsIgnoreCase("false") || rawVal.equalsIgnoreCase("no") || rawVal.equalsIgnoreCase("0") || rawVal.equalsIgnoreCase("off")) {
                boolVal = false;
            } else {
                context.replyRaw("<red>Invalid boolean value. Enter 'true' or 'false'.</red>");
                return true;
            }

            @SuppressWarnings("unchecked")
            TypedGameRule<Boolean> boolRule = (TypedGameRule<Boolean>) rule;
            gameRuleService.setValue(world, boolRule, boolVal);
            context.replyRaw("<green>Set gamerule <yellow>" + rule.name() + "</yellow> to <yellow>" + boolVal + "</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>");
        } else if (rule.isInteger()) {
            int intVal;
            try {
                intVal = Integer.parseInt(rawVal);
            } catch (NumberFormatException e) {
                context.replyRaw("<red>Invalid integer value for numeric gamerule.</red>");
                return true;
            }

            @SuppressWarnings("unchecked")
            TypedGameRule<Integer> intRule = (TypedGameRule<Integer>) rule;
            gameRuleService.setValue(world, intRule, intVal);
            context.replyRaw("<green>Set gamerule <yellow>" + rule.name() + "</yellow> to <yellow>" + intVal + "</yellow> in world <yellow>" + world.getName() + "</yellow>.</green>");
        } else {
            context.replyRaw("<red>Unsupported gamerule value type: " + rule.type().getSimpleName() + "</red>");
        }

        return true;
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
        if (args.length == 1) {
            return gameRuleService.getAllRules().stream().map(TypedGameRule::name).toList();
        } else if (args.length == 2) {
            Optional<TypedGameRule<?>> optRule = gameRuleService.getRule(args[0]);
            if (optRule.isPresent() && optRule.get().isBoolean()) {
                return List.of("true", "false");
            }
        } else if (args.length == 3) {
            return plugin.getServer().getWorlds().stream().map(World::getName).toList();
        }
        return List.of();
    }
}
