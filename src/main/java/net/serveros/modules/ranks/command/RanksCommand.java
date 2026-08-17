package net.serveros.modules.ranks.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.ranks.gui.RanksGui;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

/**
 * Command for browsing ranks in GUI or creating a new rank.
 * Usage: /ranks [create <id> <weight>]
 */
public class RanksCommand extends ServerOSCommand {

    private final RankService rankService;

    public RanksCommand(ServerOSPlugin plugin, RankService rankService) {
        super(
                plugin,
                "ranks",
                "Opens the Ranks GUI or manages server ranks",
                "/ranks [create <id> <weight>]",
                List.of("groups"),
                "serveros.ranks.use",
                false
        );
        this.rankService = rankService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            if (context.isPlayer()) {
                new RanksGui(getPlugin(), rankService).open(context.getPlayer());
                return true;
            }

            rankService.getRanks().thenAccept(ranks -> {
                context.reply("ranks.list.header", PlaceholderRegistry.of("count", String.valueOf(ranks.size())));
                for (Rank r : ranks) {
                    context.reply("ranks.list.entry",
                            PlaceholderRegistry.of("id", r.id()),
                            PlaceholderRegistry.of("name", r.displayName()),
                            PlaceholderRegistry.of("weight", String.valueOf(r.weight())));
                }
            });
            return true;
        }

        String sub = context.getArg(0, "").toLowerCase();
        if (sub.equals("create") && context.getArgCount() >= 3) {
            if (!context.hasPermission("serveros.ranks.create")) {
                context.reply("general.no-permission");
                return true;
            }

            String id = context.getArg(1, "").toLowerCase();
            int weight = context.getInt(2, 0);

            Rank rank = new Rank(
                    id,
                    id.substring(0, 1).toUpperCase() + id.substring(1),
                    "<gray>[" + id + "]</gray> ",
                    "",
                    weight,
                    "<white>",
                    Collections.emptySet(),
                    Collections.emptyMap(),
                    false,
                    System.currentTimeMillis(),
                    System.currentTimeMillis()
            );

            rankService.createRank(rank, context.getSender()).thenAccept(success -> {
                if (success) {
                    context.reply("ranks.created.success", PlaceholderRegistry.of("rank", id));
                } else {
                    context.reply("ranks.created.failed");
                }
            });
            return true;
        }

        context.reply("ranks.usage");
        return true;
    }
}
