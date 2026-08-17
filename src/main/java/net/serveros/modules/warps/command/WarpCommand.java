package net.serveros.modules.warps.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.warps.gui.WarpsGui;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.service.WarpService;
import net.serveros.modules.warps.service.WarpTeleportService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Command handler for {@code /warp [name]} teleporting to a warp or opening the Warps GUI.
 */
public class WarpCommand extends ServerOSCommand {

    private final WarpService warpService;
    private final WarpTeleportService teleportService;
    private final WarpsGui warpsGui;

    public WarpCommand(ServerOSPlugin plugin, WarpService warpService, WarpTeleportService teleportService, WarpsGui warpsGui) {
        super(plugin, "warp", "Teleport to a server warp or open the warps menu", "/warp [name]", List.of(), "serveros.warps.teleport", true);
        this.warpService = Objects.requireNonNull(warpService, "warpService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.warpsGui = Objects.requireNonNull(warpsGui, "warpsGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            warpsGui.open(player, 0);
            return true;
        }

        String warpName = context.getArg(0, "");
        Optional<Warp> optWarp = warpService.getWarp(warpName);

        if (optWarp.isEmpty()) {
            context.reply("warps.not-found", PlaceholderRegistry.of("warp", warpName));
            return true;
        }

        Warp warp = optWarp.get();
        if (!warpService.hasAccess(player, warp)) {
            context.reply("general.no-permission");
            return true;
        }

        teleportService.startTeleport(player, warp);
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (!context.isPlayer() || context.getArgCount() != 1) {
            return Collections.emptyList();
        }

        String search = context.getArg(0, "").toLowerCase();
        return warpService.getAccessibleWarps(context.getPlayer()).stream()
                .map(Warp::name)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
