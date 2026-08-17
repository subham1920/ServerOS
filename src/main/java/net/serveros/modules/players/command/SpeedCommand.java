package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.utility.model.SpeedType;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /speed [walk|fly] <1-10> [player]} adjusting walk or fly speed.
 */
public class SpeedCommand extends ServerOSCommand {

    private final PlayerUtilityService utilityService;

    public SpeedCommand(ServerOSPlugin plugin, PlayerUtilityService utilityService) {
        super(plugin, "speed", "Adjust walking or flying speed (1-10)", "/speed [walk|fly] <1-10> [player]", List.of(), "serveros.players.speed", false);
        this.utilityService = Objects.requireNonNull(utilityService, "utilityService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            context.reply("general.invalid-arguments", PlaceholderRegistry.of("usage", getUsage()));
            return true;
        }

        SpeedType type = SpeedType.WALK;
        int speedIndex = 0;

        String first = context.getArg(0, "").toLowerCase();
        if (first.equals("walk") || first.equals("fly")) {
            type = first.equals("fly") ? SpeedType.FLY : SpeedType.WALK;
            speedIndex = 1;
        }

        if (context.getArgCount() <= speedIndex) {
            context.reply("general.invalid-arguments", PlaceholderRegistry.of("usage", getUsage()));
            return true;
        }

        int speedVal;
        try {
            speedVal = Integer.parseInt(context.getArg(speedIndex, ""));
        } catch (NumberFormatException e) {
            context.reply("players.speed.invalid-value");
            return true;
        }

        if (speedVal < 1 || speedVal > 10) {
            context.reply("players.speed.invalid-value");
            return true;
        }

        Player target;
        if (context.getArgCount() > speedIndex + 1) {
            String targetName = context.getArg(speedIndex + 1, "");
            target = getPlugin().getServer().getPlayerExact(targetName);
            if (target == null || !target.isOnline()) {
                context.reply("general.player-not-found", PlaceholderRegistry.of("target", targetName));
                return true;
            }
        } else {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            target = context.getPlayer();
        }

        boolean success = utilityService.setSpeed(target, type, speedVal);
        if (success) {
            if (context.isPlayer() && context.getPlayer().equals(target)) {
                context.reply("players.speed.success-self",
                        PlaceholderRegistry.of("type", type.name().toLowerCase()),
                        PlaceholderRegistry.of("speed", speedVal)
                );
            } else {
                context.reply("players.speed.success-other",
                        PlaceholderRegistry.of("type", type.name().toLowerCase()),
                        PlaceholderRegistry.of("speed", speedVal),
                        PlaceholderRegistry.of("player", target.getName())
                );
            }
        } else {
            context.reply("players.speed.invalid-value");
        }

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() == 1) {
            return List.of("walk", "fly", "1", "2", "3", "4", "5", "6", "7", "8", "9", "10");
        } else if (context.getArgCount() == 2) {
            return List.of("1", "2", "3", "4", "5", "6", "7", "8", "9", "10");
        } else if (context.getArgCount() == 3) {
            String search = context.getArg(2, "").toLowerCase();
            return getPlugin().getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(search))
                    .toList();
        }
        return Collections.emptyList();
    }
}
