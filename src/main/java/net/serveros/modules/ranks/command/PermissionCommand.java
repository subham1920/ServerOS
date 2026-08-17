package net.serveros.modules.ranks.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.ranks.gui.PermissionInspectorGui;
import net.serveros.modules.ranks.model.Rank;
import net.serveros.modules.ranks.service.RankService;
import org.bukkit.entity.Player;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Command for inspecting and modifying player or rank permission nodes.
 * Usage: /permission <player|rank> <target> <node> <allow|deny|unset>
 *        /permissions [player]
 */
public class PermissionCommand extends ServerOSCommand {

    private final RankService rankService;

    public PermissionCommand(ServerOSPlugin plugin, RankService rankService) {
        super(
                plugin,
                "permission",
                "Manages player or rank permissions",
                "/permission <player|rank> <target> <node> <allow|deny|unset>",
                List.of("permissions", "perm", "perms"),
                "serveros.ranks.permissions.view",
                false
        );
        this.rankService = rankService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0 || (context.getArgCount() == 1 && !context.getArg(0, "").equalsIgnoreCase("player") && !context.getArg(0, "").equalsIgnoreCase("rank"))) {
            if (context.isPlayer()) {
                Player target = context.isPlayer() ? context.getPlayer() : null;
                if (context.getArgCount() == 1 && getPlugin().getServer() != null) {
                    Player named = getPlugin().getServer().getPlayer(context.getArg(0, ""));
                    if (named != null) target = named;
                }

                if (target != null) {
                    new PermissionInspectorGui(getPlugin(), rankService, target.getUniqueId(), target.getName()).open(context.getPlayer());
                    return true;
                }
            }
            context.reply("ranks.permission.usage");
            return true;
        }

        if (context.getArgCount() < 4) {
            context.reply("ranks.permission.usage");
            return true;
        }

        String type = context.getArg(0, "").toLowerCase();
        String targetName = context.getArg(1, "");
        String node = context.getArg(2, "").toLowerCase();
        String action = context.getArg(3, "").toLowerCase();

        if (type.equals("player")) {
            Player target = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayer(targetName) : null;
            if (target == null) {
                context.reply("players.player-not-found", PlaceholderRegistry.of("player", targetName));
                return true;
            }

            if (action.equals("unset") || action.equals("remove")) {
                rankService.unsetUserPermission(target.getUniqueId(), node, context.getSender()).thenAccept(success -> {
                    if (success) {
                        context.reply("ranks.permission.player.unset",
                                PlaceholderRegistry.of("player", target.getName()),
                                PlaceholderRegistry.of("node", node));
                    }
                });
            } else {
                boolean val = action.equals("allow") || action.equals("true") || action.equals("grant");
                rankService.setUserPermission(target.getUniqueId(), node, val, context.getSender()).thenAccept(success -> {
                    if (success) {
                        context.reply("ranks.permission.player.set",
                                PlaceholderRegistry.of("player", target.getName()),
                                PlaceholderRegistry.of("node", node),
                                PlaceholderRegistry.of("value", val ? "ALLOW" : "DENY"));
                    }
                });
            }
            return true;
        } else if (type.equals("rank")) {
            rankService.getRank(targetName.toLowerCase()).thenAccept(optRank -> {
                if (optRank.isEmpty()) {
                    context.reply("ranks.not-found", PlaceholderRegistry.of("rank", targetName));
                    return;
                }

                Rank rank = optRank.get();
                Map<String, Boolean> perms = new LinkedHashMap<>(rank.permissions());

                if (action.equals("unset") || action.equals("remove")) {
                    perms.remove(node);
                    rankService.updateRank(rank.withPermissions(perms), context.getSender()).thenAccept(success -> {
                        if (success) {
                            context.reply("ranks.permission.rank.unset",
                                    PlaceholderRegistry.of("rank", rank.displayName()),
                                    PlaceholderRegistry.of("node", node));
                        }
                    });
                } else {
                    boolean val = action.equals("allow") || action.equals("true") || action.equals("grant");
                    perms.put(node, val);
                    rankService.updateRank(rank.withPermissions(perms), context.getSender()).thenAccept(success -> {
                        if (success) {
                            context.reply("ranks.permission.rank.set",
                                    PlaceholderRegistry.of("rank", rank.displayName()),
                                    PlaceholderRegistry.of("node", node),
                                    PlaceholderRegistry.of("value", val ? "ALLOW" : "DENY"));
                        }
                    });
                }
            });
            return true;
        }

        context.reply("ranks.permission.usage");
        return true;
    }
}
