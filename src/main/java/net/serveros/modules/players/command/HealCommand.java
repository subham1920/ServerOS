package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.utility.service.PlayerUtilityService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /heal [player]} restoring health and clearing debuffs.
 */
public class HealCommand extends ServerOSCommand {

    private final PlayerUtilityService utilityService;

    public HealCommand(ServerOSPlugin plugin, PlayerUtilityService utilityService) {
        super(plugin, "heal", "Restore full health and food", "/heal [player]", List.of(), "serveros.players.heal", false);
        this.utilityService = Objects.requireNonNull(utilityService, "utilityService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            Player player = context.getPlayer();
            utilityService.heal(player);
            context.reply("players.heal.success-self");
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = getPlugin().getServer().getPlayerExact(targetName);

        if (target == null || !target.isOnline()) {
            context.reply("general.player-not-found", PlaceholderRegistry.of("target", targetName));
            return true;
        }

        utilityService.heal(target);
        context.reply("players.heal.success-other", PlaceholderRegistry.of("player", target.getName()));
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() != 1) {
            return Collections.emptyList();
        }
        String search = context.getArg(0, "").toLowerCase();
        return getPlugin().getServer().getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
