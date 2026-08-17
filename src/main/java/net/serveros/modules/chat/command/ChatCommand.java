package net.serveros.modules.chat.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.config.ConfigFile;
import net.serveros.modules.chat.gui.ChatSettingsGui;
import net.serveros.modules.chat.service.ChatService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for /chat [gui|reload|clear].
 */
public class ChatCommand extends ServerOSCommand {

    private final ChatService chatService;

    public ChatCommand(ServerOSPlugin plugin, ChatService chatService) {
        super(
                plugin,
                "chat",
                "Administrative and user command for Chat settings",
                "/chat [gui|reload|clear]",
                List.of(),
                "serveros.chat.use",
                false
        );
        this.chatService = Objects.requireNonNull(chatService, "chatService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0 || context.getArg(0, "").equalsIgnoreCase("gui")) {
            if (context.isPlayer()) {
                new ChatSettingsGui(getPlugin(), chatService, context.getPlayer()).open(context.getPlayer());
                return true;
            }
            getPlugin().getMessageService().send(context.getSender(), "chat.help");
            return true;
        }

        String sub = context.getArg(0, "").toLowerCase();
        switch (sub) {
            case "reload" -> {
                if (!context.getSender().hasPermission("serveros.chat.admin")) {
                    getPlugin().getMessageService().send(context.getSender(), "general.no-permission");
                    return true;
                }
                ConfigFile cf = getPlugin().getConfigurationService().getModuleConfig("chat");
                if (cf != null) {
                    cf.reload();
                    chatService.reloadConfig(cf);
                }
                getPlugin().getMessageService().send(context.getSender(), "chat.reload.success");
                return true;
            }
            case "clear" -> {
                if (!context.getSender().hasPermission("serveros.chat.admin")) {
                    getPlugin().getMessageService().send(context.getSender(), "general.no-permission");
                    return true;
                }
                Player initiator = context.isPlayer() ? context.getPlayer() : null;
                chatService.clearChat(initiator);
                return true;
            }
            default -> {
                getPlugin().getMessageService().send(context.getSender(), "chat.help");
                return true;
            }
        }
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() == 1) {
            if (context.getSender().hasPermission("serveros.chat.admin")) {
                return List.of("gui", "reload", "clear");
            }
            return List.of("gui");
        }
        return Collections.emptyList();
    }
}
