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
 * Command handler for /unignore <player>.
 */
public class UnignoreCommand extends ServerOSCommand {

    private final ChatService chatService;

    public UnignoreCommand(ServerOSPlugin plugin, ChatService chatService) {
        super(
                plugin,
                "unignore",
                "Unignores a previously ignored player",
                "/unignore <player>",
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
            getPlugin().getMessageService().send(player, "chat.unignore.usage");
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayerExact(targetName) : null;
        if (target == null) {
            getPlugin().getMessageService().send(player, "chat.player-not-found",
                    PlaceholderRegistry.of("player", targetName)
            );
            return true;
        }

        if (!chatService.getIgnoreService().isIgnored(player.getUniqueId(), target.getUniqueId())) {
            getPlugin().getMessageService().send(player, "chat.unignore.not-ignored",
                    PlaceholderRegistry.of("player", target.getName())
            );
            return true;
        }

        chatService.getIgnoreService().unignorePlayer(player.getUniqueId(), target.getUniqueId()).thenRun(() -> {
            getPlugin().getMessageService().send(player, "chat.unignore.success",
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
                    .filter(n -> n.toLowerCase().startsWith(prefix))
                    .toList();
        }
        return Collections.emptyList();
    }
}
