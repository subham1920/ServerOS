package net.serveros.modules.warps.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.warps.gui.WarpConfirmDeleteGui;
import net.serveros.modules.warps.gui.WarpsGui;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.service.WarpService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Command handler for {@code /delwarp [name]} deleting a warp or opening deletion workflows.
 */
public class DelWarpCommand extends ServerOSCommand {

    private final WarpService warpService;
    private final WarpsGui warpsGui;
    private final WarpConfirmDeleteGui confirmDeleteGui;

    public DelWarpCommand(ServerOSPlugin plugin, WarpService warpService, WarpsGui warpsGui, WarpConfirmDeleteGui confirmDeleteGui) {
        super(plugin, "delwarp", "Delete a server warp", "/delwarp [name]", List.of("deletewarp", "remwarp"), "serveros.warps.delete", true);
        this.warpService = Objects.requireNonNull(warpService, "warpService cannot be null");
        this.warpsGui = Objects.requireNonNull(warpsGui, "warpsGui cannot be null");
        this.confirmDeleteGui = Objects.requireNonNull(confirmDeleteGui, "confirmDeleteGui cannot be null");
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

        confirmDeleteGui.open(player, optWarp.get());
        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (!context.isPlayer() || context.getArgCount() != 1) {
            return Collections.emptyList();
        }

        String search = context.getArg(0, "").toLowerCase();
        return warpService.getAllWarps().stream()
                .map(Warp::name)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
