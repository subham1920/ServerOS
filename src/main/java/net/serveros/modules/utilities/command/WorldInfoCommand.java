package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.utilities.gui.WorldInfoGui;
import net.serveros.modules.utilities.service.WorldInfoService;
import org.bukkit.World;

import java.util.List;
import java.util.Objects;

/**
 * Command displaying detailed world environment metadata and dimensions (/worldinfo).
 */
public class WorldInfoCommand extends ServerOSCommand {

    private final WorldInfoService worldInfoService;
    private final WorldInfoGui worldInfoGui;

    public WorldInfoCommand(ServerOSPlugin plugin, WorldInfoService worldInfoService, WorldInfoGui worldInfoGui) {
        super(
                plugin,
                "worldinfo",
                "Displays detailed world environment metadata",
                "/worldinfo [world]",
                List.of("winfo", "world"),
                "serveros.utilities.world",
                false
        );
        this.worldInfoService = Objects.requireNonNull(worldInfoService, "worldInfoService cannot be null");
        this.worldInfoGui = Objects.requireNonNull(worldInfoGui, "worldInfoGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        String[] args = context.getArgs();

        World world;
        if (args.length >= 1) {
            world = plugin.getServer().getWorld(args[0]);
            if (world == null) {
                context.replyRaw("<red>Could not find world '" + args[0] + "'.</red>");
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

        if (context.isPlayer()) {
            worldInfoGui.open(context.getPlayer(), world);
            return true;
        }

        boolean canViewSeed = context.hasPermission("serveros.utilities.world.seed");
        WorldInfoService.WorldMetadata meta = worldInfoService.getWorldMetadata(world, canViewSeed);

        context.replyRaw("<dark_gray>==================== [ <gradient:#00c6ff:#0072ff><bold>World Info: " + meta.name() + "</bold></gradient> ] ====================</dark_gray>");
        context.replyRaw("<gray>• Dimension / Env: <yellow>" + meta.environment() + "</yellow> (UUID: " + meta.uuid() + ")</gray>");
        context.replyRaw("<gray>• Difficulty: <gold><bold>" + meta.difficulty() + "</bold></gold></gray>");
        context.replyRaw("<gray>• Time & Weather: <yellow>" + meta.timeTicks() + " ticks</yellow> | <white>" + meta.weather() + "</white></gray>");
        context.replyRaw("<gray>• Chunks / Entities: <yellow>" + meta.loadedChunks() + " chunks</yellow> | <yellow>" + meta.entityCount() + " entities</yellow></gray>");
        context.replyRaw("<gray>• Spawn: <white>X=" + String.format("%.1f", meta.spawnLocation().getX()) + ", Y=" + String.format("%.1f", meta.spawnLocation().getY()) + ", Z=" + String.format("%.1f", meta.spawnLocation().getZ()) + "</white></gray>");
        context.replyRaw("<gray>• Seed: " + (canViewSeed ? "<green>" + meta.seedString() + "</green>" : "<red>Protected</red>") + "</gray>");
        context.replyRaw("<dark_gray>========================================================================</dark_gray>");

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        String[] args = context.getArgs();
        if (args.length == 1) {
            return plugin.getServer().getWorlds().stream().map(World::getName).toList();
        }
        return List.of();
    }
}
