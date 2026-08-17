package net.serveros.modules.utilities.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.utilities.gui.ServerUtilsGui;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Objects;

/**
 * Command opening the central Server Utilities administrative hub GUI.
 */
public class ServerUtilsCommand extends ServerOSCommand {

    private final ServerUtilsGui serverUtilsGui;

    public ServerUtilsCommand(ServerOSPlugin plugin, ServerUtilsGui serverUtilsGui) {
        super(
                plugin,
                "serverutils",
                "Opens the Server Utilities administrative menu",
                "/serverutils",
                List.of("utils", "sutils"),
                "serveros.utilities.use",
                false
        );
        this.serverUtilsGui = Objects.requireNonNull(serverUtilsGui, "serverUtilsGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (!context.isPlayer()) {
            context.replyRaw("<red>The Server Utilities dashboard can only be opened by in-game administrators.</red>");
            context.replyRaw("<gray>Use subcommands like <white>/time</white>, <white>/weather</white>, <white>/maintenance</white>, <white>/diagnostics</white> from console.</gray>");
            return true;
        }

        Player player = context.getPlayer();
        serverUtilsGui.open(player);
        return true;
    }
}
