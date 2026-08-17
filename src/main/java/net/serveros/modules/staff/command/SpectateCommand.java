package net.serveros.modules.staff.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.staff.service.SpectateService;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Command for spectating a player's first-person perspective.
 * Usage: /spectate [player], /spec [player]
 */
public class SpectateCommand extends ServerOSCommand {

    private final SpectateService spectateService;

    public SpectateCommand(ServerOSPlugin plugin, SpectateService spectateService) {
        super(
                plugin,
                "spectate",
                "Spectates a target player perspective",
                "/spectate [player]",
                List.of("spec"),
                "serveros.staff.spectate",
                true
        );
        this.spectateService = spectateService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (!context.isPlayer()) {
            context.reply("general.player-only");
            return true;
        }

        Player staff = context.getPlayer();

        if (context.getArgCount() == 0) {
            if (spectateService.isSpectating(staff.getUniqueId())) {
                spectateService.stopSpectating(staff);
                return true;
            }
            context.reply("staff.spectate.usage");
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayer(targetName) : null;

        if (target == null) {
            context.reply("players.player-not-found", PlaceholderRegistry.of("player", targetName));
            return true;
        }

        if (target.equals(staff)) {
            context.reply("staff.spectate.cannot-self");
            return true;
        }

        spectateService.startSpectating(staff, target);
        return true;
    }

    public List<String> onTabComplete(CommandContext context) {
        if (context.getArgCount() <= 1 && getPlugin().getServer() != null) {
            List<String> list = new ArrayList<>();
            String prefix = context.getArg(0, "").toLowerCase(Locale.ROOT);
            for (Player p : getPlugin().getServer().getOnlinePlayers()) {
                if (p.getName().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    list.add(p.getName());
                }
            }
            return list;
        }
        return Collections.emptyList();
    }
}
