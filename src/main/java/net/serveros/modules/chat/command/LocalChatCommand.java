package net.serveros.modules.chat.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.chat.model.ChatChannel;
import net.serveros.modules.chat.service.ChatService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for /local [message] or /l.
 */
public class LocalChatCommand extends ServerOSCommand {

    private final ChatService chatService;

    public LocalChatCommand(ServerOSPlugin plugin, ChatService chatService) {
        super(
                plugin,
                "local",
                "Sends a message to Local proximity chat or switches active channel",
                "/local [message]",
                List.of("l"),
                "serveros.chat.local",
                true
        );
        this.chatService = Objects.requireNonNull(chatService, "chatService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            chatService.getChannelService().setActiveChannel(player, ChatChannel.LOCAL);
            getPlugin().getMessageService().send(player, "chat.channel.switched",
                    PlaceholderRegistry.of("channel", ChatChannel.LOCAL.getDisplayName())
            );
            return true;
        }

        String msg = String.join(" ", context.getArgs());
        ChatChannel prev = chatService.getChannelService().getActiveChannel(player);
        chatService.getChannelService().setActiveChannel(player, ChatChannel.LOCAL);
        try {
            player.chat(msg);
        } finally {
            chatService.getChannelService().setActiveChannel(player, prev);
        }
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        return Collections.emptyList();
    }
}
