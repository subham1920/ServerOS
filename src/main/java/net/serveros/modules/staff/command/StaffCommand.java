package net.serveros.modules.staff.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.players.gui.PlayerListGui;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.staff.gui.StaffModeGui;
import net.serveros.modules.staff.service.SpectateService;
import net.serveros.modules.staff.service.StaffChatService;
import net.serveros.modules.staff.service.StaffModeService;
import net.serveros.modules.staff.service.StaffNotificationService;
import net.serveros.modules.staff.service.VanishService;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Master command for toggling Staff Mode or opening the Staff Mode Command Center GUI.
 * Usage: /staff, /staffmode, /sm
 */
public class StaffCommand extends ServerOSCommand {

    private final StaffModeService staffModeService;
    private final VanishService vanishService;
    private final SpectateService spectateService;
    private final StaffChatService staffChatService;
    private final StaffNotificationService notificationService;
    private final PlayerListGui playerListGui;
    private final InventoryService inventoryService;
    private final InventorySyncService inventorySyncService;
    private final PlayerProfileService profileService;

    public StaffCommand(
            ServerOSPlugin plugin,
            StaffModeService staffModeService,
            VanishService vanishService,
            SpectateService spectateService,
            StaffChatService staffChatService,
            StaffNotificationService notificationService,
            PlayerListGui playerListGui,
            InventoryService inventoryService,
            InventorySyncService inventorySyncService,
            PlayerProfileService profileService
    ) {
        super(
                plugin,
                "staff",
                "Opens the Staff Mode Command Center or toggles Staff Mode",
                "/staff",
                List.of("staffmode", "sm"),
                "serveros.staff.mode",
                true
        );
        this.staffModeService = staffModeService;
        this.vanishService = vanishService;
        this.spectateService = spectateService;
        this.staffChatService = staffChatService;
        this.notificationService = notificationService;
        this.playerListGui = playerListGui;
        this.inventoryService = inventoryService;
        this.inventorySyncService = inventorySyncService;
        this.profileService = profileService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (!context.isPlayer()) {
            context.reply("general.player-only");
            return true;
        }

        Player staff = context.getPlayer();

        if (context.getArgCount() == 0) {
            new StaffModeGui(
                    getPlugin(),
                    staffModeService,
                    vanishService,
                    spectateService,
                    staffChatService,
                    notificationService,
                    playerListGui,
                    inventoryService,
                    inventorySyncService,
                    profileService
            ).open(staff);
            return true;
        }

        String sub = context.getArg(0, "").toLowerCase();
        if (sub.equals("toggle") || sub.equals("switch")) {
            if (staffModeService.isInStaffMode(staff.getUniqueId())) {
                staffModeService.exitStaffMode(staff);
            } else {
                staffModeService.enterStaffMode(staff);
            }
            return true;
        }

        if (sub.equals("on") || sub.equals("enter")) {
            staffModeService.enterStaffMode(staff);
            return true;
        }

        if (sub.equals("off") || sub.equals("exit") || sub.equals("leave")) {
            staffModeService.exitStaffMode(staff);
            return true;
        }

        new StaffModeGui(
                getPlugin(),
                staffModeService,
                vanishService,
                spectateService,
                staffChatService,
                notificationService,
                playerListGui,
                inventoryService,
                inventorySyncService,
                profileService
        ).open(staff);
        return true;
    }
}
