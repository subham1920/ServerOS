package net.serveros.modules.staff.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.staff.service.StaffNotificationService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Command for toggling vanish state for self or other staff members.
 * Usage: /vanish [player]
 */
public class VanishCommand extends ServerOSCommand {

    private final VanishService vanishService;
    private final StaffNotificationService notificationService;

    public VanishCommand(
            ServerOSPlugin plugin,
            VanishService vanishService,
            StaffNotificationService notificationService
    ) {
        super(
                plugin,
                "vanish",
                "Toggles player vanish state",
                "/vanish [player]",
                List.of("v"),
                "serveros.staff.vanish",
                true
        );
        this.vanishService = vanishService;
        this.notificationService = notificationService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (!context.isPlayer()) {
            context.reply("general.player-only");
            return true;
        }

        Player staff = context.getPlayer();

        if (context.getArgCount() == 0) {
            boolean currentlyVanished = vanishService.isVanished(staff);
            vanishService.setVanished(staff, !currentlyVanished);
            notificationService.notifyVanish(staff, !currentlyVanished);
            return true;
        }

        String targetName = context.getArg(0, "");
        Player target = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayer(targetName) : null;

        if (target == null) {
            context.reply("players.player-not-found", PlaceholderRegistry.of("player", targetName));
            return true;
        }

        boolean targetVanished = vanishService.isVanished(target);
        vanishService.setVanished(target, !targetVanished);
        notificationService.notifyVanish(target, !targetVanished);

        context.reply(targetVanished ? "staff.vanish.target-revealed" : "staff.vanish.target-vanished",
                PlaceholderRegistry.of("player", target.getName()));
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
