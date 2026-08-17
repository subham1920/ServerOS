package net.serveros.modules.ranks.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.TextUtils;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Command for setting a player's rank permanently or temporarily.
 * Usage: /setrank <player> <rank> [duration]
 */
public class SetRankCommand extends ServerOSCommand {

    private final RankService rankService;

    public SetRankCommand(ServerOSPlugin plugin, RankService rankService) {
        super(
                plugin,
                "setrank",
                "Assigns a rank to a player",
                "/setrank <player> <rank> [duration]",
                List.of(),
                "serveros.ranks.assign",
                false
        );
        this.rankService = rankService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() < 2) {
            context.reply("ranks.setrank.usage");
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayer(targetName) : null;

        if (target == null) {
            context.reply("players.player-not-found", PlaceholderRegistry.of("player", targetName));
            return true;
        }

        String rankId = context.getArg(1, "").toLowerCase();
        long durationMillis = 0L;

        if (context.getArgCount() >= 3) {
            String durStr = context.getArg(2, "");
            durationMillis = parseDuration(durStr);
        }

        final long duration = durationMillis;
        rankService.setPlayerRank(target.getUniqueId(), rankId, duration, context.getSender()).thenAccept(success -> {
            if (success) {
                context.reply("ranks.assigned.success",
                        PlaceholderRegistry.of("player", target.getName()),
                        PlaceholderRegistry.of("rank", rankId));
            } else {
                context.reply("ranks.assigned.failed");
            }
        });

        return true;
    }

    private long parseDuration(String str) {
        if (str == null || str.isBlank() || str.equalsIgnoreCase("permanent") || str.equalsIgnoreCase("perm")) {
            return 0L;
        }
        try {
            char unit = Character.toLowerCase(str.charAt(str.length() - 1));
            long amount = Long.parseLong(str.substring(0, str.length() - 1));
            return switch (unit) {
                case 's' -> amount * 1000L;
                case 'm' -> amount * 60 * 1000L;
                case 'h' -> amount * 3600 * 1000L;
                case 'd' -> amount * 86400 * 1000L;
                case 'w' -> amount * 7 * 86400 * 1000L;
                default -> Long.parseLong(str) * 1000L;
            };
        } catch (Exception e) {
            return 0L;
        }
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
