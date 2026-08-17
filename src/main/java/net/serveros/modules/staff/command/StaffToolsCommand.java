package net.serveros.modules.staff.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.staff.model.StaffSession;
import net.serveros.modules.staff.service.StaffInventoryService;
import net.serveros.modules.staff.service.StaffModeService;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.Optional;

/**
 * Command for re-equipping staff tools if lost or cleared during Staff Mode.
 * Usage: /stafftools, /stools
 */
public class StaffToolsCommand extends ServerOSCommand {

    private final StaffModeService staffModeService;
    private final StaffInventoryService inventoryService;

    public StaffToolsCommand(ServerOSPlugin plugin, StaffModeService staffModeService, StaffInventoryService inventoryService) {
        super(
                plugin,
                "stafftools",
                "Re-equips Staff Mode tools",
                "/stafftools",
                List.of("stools"),
                "serveros.staff.mode",
                true
        );
        this.staffModeService = staffModeService;
        this.inventoryService = inventoryService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (!context.isPlayer()) {
            context.reply("general.player-only");
            return true;
        }

        Player staff = context.getPlayer();

        if (!staffModeService.isInStaffMode(staff.getUniqueId())) {
            context.reply("staff.mode.not-in-mode");
            return true;
        }

        Optional<StaffSession> opt = staffModeService.getSession(staff.getUniqueId());
        if (opt.isPresent()) {
            inventoryService.equipStaffHotbar(staff, opt.get().sessionUuid());
            context.reply("staff.tools.reequipped");
        }
        return true;
    }
}
