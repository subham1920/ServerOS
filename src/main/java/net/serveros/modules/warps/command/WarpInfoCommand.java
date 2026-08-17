package net.serveros.modules.warps.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.warps.model.Warp;
import net.serveros.modules.warps.model.WarpStatus;
import net.serveros.modules.warps.service.WarpService;
import net.serveros.modules.warps.service.WarpTeleportService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Command handler for {@code /warpinfo <name>} displaying detailed metadata and status for a warp.
 */
public class WarpInfoCommand extends ServerOSCommand {

    private final WarpService warpService;
    private final WarpTeleportService teleportService;

    public WarpInfoCommand(ServerOSPlugin plugin, WarpService warpService, WarpTeleportService teleportService) {
        super(plugin, "warpinfo", "Display detailed information for a warp", "/warpinfo <name>", List.of("winfo"), "serveros.warps.info", false);
        this.warpService = Objects.requireNonNull(warpService, "warpService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            context.reply("general.invalid-arguments", PlaceholderRegistry.of("usage", getUsage()));
            return true;
        }

        String warpName = context.getArg(0, "");
        Optional<Warp> optWarp = warpService.getWarp(warpName);

        if (optWarp.isEmpty()) {
            context.reply("warps.not-found", PlaceholderRegistry.of("warp", warpName));
            return true;
        }

        Warp warp = optWarp.get();
        Player player = context.isPlayer() ? context.getPlayer() : null;
        WarpStatus status = teleportService.evaluateWarpStatus(player, warp);

        context.replyRaw("<dark_gray>==================== [ <gradient:#00c6ff:#0072ff><bold>Warp Info</bold></gradient> ] ====================</dark_gray>");
        context.replyRaw("<gray>• Name: <white>" + warp.name() + "</white></gray>");
        if (!warp.description().isBlank()) {
            context.replyRaw("<gray>• Description: <white><i>\"" + warp.description() + "\"</i></white></gray>");
        }
        context.replyRaw("<gray>• Creator: <white>" + warp.creatorName() + "</white></gray>");
        context.replyRaw("<gray>• World: <white>" + warp.worldName() + "</white></gray>");
        context.replyRaw("<gray>• Coordinates: <white>" + String.format("%.2f, %.2f, %.2f (yaw: %.1f, pitch: %.1f)", warp.x(), warp.y(), warp.z(), warp.yaw(), warp.pitch()) + "</white></gray>");
        context.replyRaw("<gray>• Icon: <white>" + warp.icon().name() + "</white></gray>");
        context.replyRaw("<gray>• Access Type: " + warp.accessType().getDisplayName() + "</gray>");
        if (warp.customPermission() != null && !warp.customPermission().isBlank()) {
            context.replyRaw("<gray>• Required Permission: <gold>" + warp.customPermission() + "</gold></gray>");
        }
        context.replyRaw("<gray>• Status: " + (status == WarpStatus.AVAILABLE ? "<green>AVAILABLE</green>" : "<red>" + status.name() + "</red>") + "</gray>");
        context.replyRaw("<dark_gray>========================================================================</dark_gray>");

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() != 1) {
            return Collections.emptyList();
        }

        String search = context.getArg(0, "").toLowerCase();
        return warpService.getAllWarps().stream()
                .map(Warp::name)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
