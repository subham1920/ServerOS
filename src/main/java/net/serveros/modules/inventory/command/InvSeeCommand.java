package net.serveros.modules.inventory.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.core.util.ValidationUtils;
import net.serveros.modules.inventory.gui.InventoryPlayerSelectionGui;
import net.serveros.modules.inventory.gui.InventoryViewerGui;
import net.serveros.modules.inventory.service.InventoryService;
import net.serveros.modules.inventory.service.InventorySyncService;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * Command to inspect an online or offline player's inventory via a GUI-first workflow.
 * Usage: /invsee [player]
 */
public class InvSeeCommand extends ServerOSCommand {

    private final InventoryService inventoryService;
    private final InventorySyncService syncService;
    private final PlayerProfileService profileService;

    public InvSeeCommand(
            ServerOSPlugin plugin,
            InventoryService inventoryService,
            InventorySyncService syncService,
            PlayerProfileService profileService
    ) {
        super(
                plugin,
                "invsee",
                "Opens the inventory viewer for an online or offline player",
                "/invsee [player]",
                List.of("inventory", "inv"),
                "serveros.inventory.view",
                true
        );
        this.inventoryService = inventoryService;
        this.syncService = syncService;
        this.profileService = profileService;
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (!context.isPlayer()) {
            context.reply("general.player-only");
            return true;
        }

        Player viewer = context.getPlayer();

        if (context.getArgCount() == 0) {
            new InventoryPlayerSelectionGui(getPlugin(), inventoryService, syncService, profileService, false).open(viewer);
            return true;
        }

        String targetName = context.getArg(0, "");
        Player online = (getPlugin().getServer() != null) ? getPlugin().getServer().getPlayer(targetName) : null;

        if (online != null) {
            new InventoryViewerGui(getPlugin(), inventoryService, syncService, profileService, online.getUniqueId(), online.getName()).open(viewer);
            return true;
        }

        UUID parsedUuid = ValidationUtils.parseUUID(targetName);
        if (parsedUuid != null && getPlugin().getServer() != null) {
            OfflinePlayer off = getPlugin().getServer().getOfflinePlayer(parsedUuid);
            String name = (off.getName() != null) ? off.getName() : targetName;
            new InventoryViewerGui(getPlugin(), inventoryService, syncService, profileService, parsedUuid, name).open(viewer);
            return true;
        }

        if (profileService != null) {
            profileService.resolveTargetUuid(targetName).thenAccept(optUuid -> {
                if (getPlugin().getServer() != null) {
                    getPlugin().getServer().getScheduler().runTask(getPlugin(), () -> {
                        if (optUuid.isPresent()) {
                            UUID uuid = optUuid.get();
                            OfflinePlayer off = getPlugin().getServer().getOfflinePlayer(uuid);
                            String name = (off.getName() != null) ? off.getName() : targetName;
                            new InventoryViewerGui(getPlugin(), inventoryService, syncService, profileService, uuid, name).open(viewer);
                        } else {
                            context.reply("players.player-not-found", PlaceholderRegistry.of("player", targetName));
                        }
                    });
                }
            });
            return true;
        }

        context.reply("players.player-not-found", PlaceholderRegistry.of("player", targetName));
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
