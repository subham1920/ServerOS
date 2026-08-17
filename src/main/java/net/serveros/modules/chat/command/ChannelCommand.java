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
 * Command handler for /channel [global|local] or /ch.
 */
public class ChannelCommand extends ServerOSCommand {

    private final ChatService chatService;

    public ChannelCommand(ServerOSPlugin plugin, ChatService chatService) {
        super(
                plugin,
                "channel",
                "Switches or views your active chat channel",
                "/channel [global|local]",
                List.of("ch"),
                "serveros.chat.use",
                true
        );
        this.chatService = Objects.requireNonNull(chatService, "chatService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            ChatChannel current = chatService.getChannelService().getActiveChannel(player);
            getPlugin().getMessageService().send(player, "chat.channel.current",
                    PlaceholderRegistry.of("channel", current.getDisplayName())
            );
            return true;
        }

        String targetStr = context.getArg(0, "").toLowerCase();
        ChatChannel targetChannel = ChatChannel.fromString(targetStr, null);
        if (targetChannel == null) {
            getPlugin().getMessageService().send(player, "chat.channel.invalid");
            return true;
        }

        if (targetChannel == ChatChannel.LOCAL && !player.hasPermission("serveros.chat.local")) {
            getPlugin().getMessageService().send(player, "chat.channel.no-permission");
            return true;
        }

        chatService.getChannelService().setActiveChannel(player, targetChannel);
        getPlugin().getMessageService().send(player, "chat.channel.switched",
                PlaceholderRegistry.of("channel", targetChannel.getDisplayName())
        );
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() == 1) {
            return List.of("global", "local");
        }
        return Collections.emptyList();
    }
}
