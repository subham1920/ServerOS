package net.serveros.modules.chat.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.chat.service.ChatService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Command handler for /ignorelist.
 */
public class IgnoreListCommand extends ServerOSCommand {

    private final ChatService chatService;

    public IgnoreListCommand(ServerOSPlugin plugin, ChatService chatService) {
        super(
                plugin,
                "ignorelist",
                "Displays your list of currently ignored players",
                "/ignorelist",
                List.of(),
                "serveros.chat.ignore",
                true
        );
        this.chatService = Objects.requireNonNull(chatService, "chatService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        Set<UUID> ignored = chatService.getIgnoreService().getIgnoredPlayers(player.getUniqueId());
        if (ignored.isEmpty()) {
            getPlugin().getMessageService().send(player, "chat.ignorelist.empty");
            return true;
        }

        String names = ignored.stream()
                .map(uuid -> {
                    if (getPlugin().getServer() != null) {
                        Player p = getPlugin().getServer().getPlayer(uuid);
                        if (p != null) return p.getName();
                        OfflinePlayer op = getPlugin().getServer().getOfflinePlayer(uuid);
                        if (op.getName() != null) return op.getName();
                    }
                    return uuid.toString().substring(0, 8);
                })
                .collect(Collectors.joining(", "));

        getPlugin().getMessageService().send(player, "chat.ignorelist.header",
                PlaceholderRegistry.of("count", String.valueOf(ignored.size())),
                PlaceholderRegistry.of("players", names)
        );
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        return Collections.emptyList();
    }
}
