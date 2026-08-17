package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.utilities.service.DifficultyService;
import org.bukkit.Difficulty;
import org.bukkit.World;

import java.util.List;
import java.util.Objects;

/**
 * Command configuring world difficulty settings (/difficulty).
 */
public class DifficultyCommand extends ServerOSCommand {

    private final DifficultyService difficultyService;

    public DifficultyCommand(ServerOSPlugin plugin, DifficultyService difficultyService) {
        super(
                plugin,
                "difficulty",
                "Sets or queries world difficulty",
                "/difficulty <peaceful|easy|normal|hard> [world]",
                List.of("diff"),
                "serveros.utilities.difficulty",
                false
        );
        this.difficultyService = Objects.requireNonNull(difficultyService, "difficultyService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String[] args = context.getArgs();

        if (args.length == 0) {
            if (context.isPlayer()) {
                World world = context.getPlayer().getWorld();
                Difficulty current = difficultyService.getDifficulty(world);
                context.replyRaw("<gray>Difficulty in world <yellow>" + world.getName() + "</yellow>: <gold><bold>" + current.name() + "</bold></gold></gray>");
            } else {
                context.replyRaw("<gray>Usage: <white>/difficulty <peaceful|easy|normal|hard> [world]</white></gray>");
            }
            return true;
        }

        Difficulty targetDiff = difficultyService.parseDifficulty(args[0]);
        if (targetDiff == null) {
            context.replyRaw("<red>Invalid difficulty. Choose: peaceful, easy, normal, or hard.</red>");
            return true;
        }

        World world;
        if (args.length >= 2) {
            world = plugin.getServer().getWorld(args[1]);
            if (world == null) {
                context.replyRaw("<red>Could not find world '" + args[1] + "'.</red>");
                return true;
            }
        } else if (context.isPlayer()) {
            world = context.getPlayer().getWorld();
        } else {
            world = plugin.getServer().getWorlds().isEmpty() ? null : plugin.getServer().getWorlds().get(0);
        }

        if (world == null) {
            context.replyRaw("<red>Could not resolve world.</red>");
            return true;
        }

        difficultyService.setDifficulty(world, targetDiff);
        context.replyRaw("<green>Set difficulty of world <yellow>" + world.getName() + "</yellow> to <yellow>" + targetDiff.name() + "</yellow>.</green>");
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        String[] args = context.getArgs();
        if (args.length == 1) {
            return List.of("peaceful", "easy", "normal", "hard");
        } else if (args.length == 2) {
            return plugin.getServer().getWorlds().stream().map(World::getName).toList();
        }
        return List.of();
    }
}
