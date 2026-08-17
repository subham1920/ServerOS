package net.serveros.modules.tpa.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.tpa.service.TpaService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /tptoggle} toggling acceptance of incoming teleport requests.
 */
public class TpToggleCommand extends ServerOSCommand {

    private final TpaService tpaService;

    public TpToggleCommand(ServerOSPlugin plugin, TpaService tpaService) {
        super(plugin, "tptoggle", "Toggle whether you accept incoming teleport requests", "/tptoggle", List.of("tpatoggle"), "serveros.tpa.toggle", true);
        this.tpaService = Objects.requireNonNull(tpaService, "tpaService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();
        boolean disabled = tpaService.toggleTeleport(player);

        if (disabled) {
            context.reply("tpa.toggle-disabled");
        } else {
            context.reply("tpa.toggle-enabled");
        }

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        return Collections.emptyList();
    }
}
