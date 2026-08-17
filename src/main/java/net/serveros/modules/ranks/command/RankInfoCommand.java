package net.serveros.modules.ranks.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.ranks.service.RankService;

import java.util.List;

/**
 * Command for displaying detailed metadata for a specific rank.
 * Usage: /rankinfo <rank>
 */
public class RankInfoCommand extends ServerOSCommand {

    private final RankService rankService;

    public RankInfoCommand(ServerOSPlugin plugin, RankService rankService) {
        super(
                plugin,
                "rankinfo",
                "Displays detailed metadata and permissions for a rank",
                "/rankinfo <rank>",
                List.of("groupinfo"),
                "serveros.ranks.view",
                false
        );
        this.rankService = rankService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            context.reply("ranks.rankinfo.usage");
            return true;
        }

        String rankId = context.getArg(0, "").toLowerCase();
        rankService.getRank(rankId).thenAccept(optRank -> {
            if (optRank.isEmpty()) {
                context.reply("ranks.not-found", PlaceholderRegistry.of("rank", rankId));
                return;
            }

            var rank = optRank.get();
            context.reply("ranks.rankinfo.details",
                    PlaceholderRegistry.of("id", rank.id()),
                    PlaceholderRegistry.of("name", rank.displayName()),
                    PlaceholderRegistry.of("weight", String.valueOf(rank.weight())),
                    PlaceholderRegistry.of("prefix", rank.prefix().isBlank() ? "none" : rank.prefix()),
                    PlaceholderRegistry.of("suffix", rank.suffix().isBlank() ? "none" : rank.suffix()),
                    PlaceholderRegistry.of("permissions", String.valueOf(rank.permissions().size())),
                    PlaceholderRegistry.of("parents", String.join(", ", rank.parents())));
        });

        return true;
    }
}
