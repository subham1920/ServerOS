package net.serveros.modules.staff.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.staff.service.StaffChatService;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Command for sending a message directly to the staff channel or toggling staff chat mode.
 * Usage: /staffchat [message], /sc [message]
 */
public class StaffChatCommand extends ServerOSCommand {

    private final StaffChatService staffChatService;

    public StaffChatCommand(ServerOSPlugin plugin, StaffChatService staffChatService) {
        super(
                plugin,
                "staffchat",
                "Sends a message to the staff channel or toggles staff chat",
                "/staffchat [message]",
                List.of("sc"),
                "serveros.staff.chat",
                false
        );
        this.staffChatService = staffChatService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            Player player = context.getPlayer();
            boolean toggled = staffChatService.toggle(player.getUniqueId());
            context.reply(toggled ? "staff.chat.toggled-on" : "staff.chat.toggled-off");
            return true;
        }

        String message = context.getArgsAsString(0);
        staffChatService.broadcastStaffMessage(context.getSender(), message);
        return true;
    }
}
