package net.serveros.modules.chat.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.chat.service.ChatService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for /ignore <player>.
 */
public class IgnoreCommand extends ServerOSCommand {

    private final ChatService chatService;

    public IgnoreCommand(ServerOSPlugin plugin, ChatService chatService) {
        super(
                plugin,
                "ignore",
                "Ignores public chat messages from a specific player",
                "/ignore <player>",
                List.of(),
                "serveros.chat.ignore",
                true
        );
        this.chatService = Objects.requireNonNull(chatService, "chatService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            getPlugin().getMessageService().send(player, "chat.ignore.usage");
            return true;
        }

        String targetName = context.getArg(0, "");
        if (targetName.equalsIgnoreCase(player.getName())) {
            getPlugin().getMessageService().send(player, "chat.ignore.self");
            return true;
        }

        Player target = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayerExact(targetName) : null;
        if (target == null) {
            getPlugin().getMessageService().send(player, "chat.player-not-found",
                    PlaceholderRegistry.of("player", targetName)
            );
            return true;
        }

        if (target.hasPermission("serveros.staff.mode") || target.hasPermission("serveros.chat.admin")) {
            getPlugin().getMessageService().send(player, "chat.ignore.staff-blocked");
            return true;
        }

        chatService.getIgnoreService().ignorePlayer(player.getUniqueId(), target.getUniqueId()).thenRun(() -> {
            getPlugin().getMessageService().send(player, "chat.ignore.success",
                    PlaceholderRegistry.of("player", target.getName())
            );
        });
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() == 1 && getPlugin().getServer() != null) {
            String prefix = context.getArg(0, "").toLowerCase();
            return getPlugin().getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(n -> !n.equalsIgnoreCase(context.getSender().getName()) && n.toLowerCase().startsWith(prefix))
                    .toList();
        }
        return Collections.emptyList();
    }
}
