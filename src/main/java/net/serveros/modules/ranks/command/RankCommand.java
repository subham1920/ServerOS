package net.serveros.modules.ranks.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.ranks.gui.PlayerRankGui;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Command for inspecting or assigning a player's rank.
 * Usage: /rank [player]
 */
public class RankCommand extends ServerOSCommand {

    private final RankService rankService;

    public RankCommand(ServerOSPlugin plugin, RankService rankService) {
        super(
                plugin,
                "rank",
                "Displays or manages a player's rank",
                "/rank [player]",
                List.of(),
                "serveros.ranks.view",
                false
        );
        this.rankService = rankService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }

            Player player = context.getPlayer();
            rankService.getPlayerEffectiveRank(player.getUniqueId()).thenAccept(eff -> {
                context.reply("ranks.info.self",
                        PlaceholderRegistry.of("rank", eff.displayName()),
                        PlaceholderRegistry.of("weight", String.valueOf(eff.weight())),
                        PlaceholderRegistry.of("prefix", eff.prefix()),
                        PlaceholderRegistry.of("suffix", eff.suffix()));
            });
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayer(targetName) : null;

        if (target == null) {
            context.reply("players.player-not-found", PlaceholderRegistry.of("player", targetName));
            return true;
        }

        if (context.isPlayer() && context.hasPermission("serveros.ranks.assign")) {
            new PlayerRankGui(getPlugin(), rankService, target.getUniqueId(), target.getName()).open(context.getPlayer());
            return true;
        }

        rankService.getPlayerEffectiveRank(target.getUniqueId()).thenAccept(eff -> {
            context.reply("ranks.info.other",
                    PlaceholderRegistry.of("player", target.getName()),
                    PlaceholderRegistry.of("rank", eff.displayName()),
                    PlaceholderRegistry.of("weight", String.valueOf(eff.weight())),
                    PlaceholderRegistry.of("prefix", eff.prefix()),
                    PlaceholderRegistry.of("suffix", eff.suffix()));
        });
        return true;
    }

    public List<String> onTabComplete(CommandContext context) {
        if (context.getArgCount() <= 1 && getPlugin().getServer() != null) {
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
