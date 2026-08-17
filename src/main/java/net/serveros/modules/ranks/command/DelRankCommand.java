package net.serveros.modules.ranks.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Command for removing a player's assigned rank and resetting to default.
 * Usage: /delrank <player> <rank>
 */
public class DelRankCommand extends ServerOSCommand {

    private final RankService rankService;

    public DelRankCommand(ServerOSPlugin plugin, RankService rankService) {
        super(
                plugin,
                "delrank",
                "Removes an assigned rank from a player",
                "/delrank <player> <rank>",
                List.of("removerank"),
                "serveros.ranks.remove",
                false
        );
        this.rankService = rankService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() < 2) {
            context.reply("ranks.delrank.usage");
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayer(targetName) : null;

        if (target == null) {
            context.reply("players.player-not-found", PlaceholderRegistry.of("player", targetName));
            return true;
        }

        String rankId = context.getArg(1, "").toLowerCase();

        rankService.removePlayerRank(target.getUniqueId(), rankId, context.getSender()).thenAccept(success -> {
            if (success) {
                context.reply("ranks.removed.success",
                        PlaceholderRegistry.of("player", target.getName()),
                        PlaceholderRegistry.of("rank", rankId));
            } else {
                context.reply("ranks.removed.failed");
            }
        });

        return true;
    }

    public List<String> onTabComplete(CommandContext context) {
        if (context.getArgCount() == 1 && getPlugin().getServer() != null) {
            List<String> list = new ArrayList<>();
            String prefix = context.getArg(0, "").toLowerCase(Locale.ROOT);
            for (Player p : getPlugin().getServer().getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    list.add(p.getName());
                }
            }
            return list;
        }
        return Collections.emptyList();
    }
}
