package net.serveros.modules.warps.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.warps.gui.WarpCreationPrompt;
import net.serveros.modules.warps.model.WarpAccessType;
import net.serveros.modules.warps.model.WarpResult;
import net.serveros.modules.warps.service.WarpService;
import net.serveros.modules.warps.service.WarpTeleportService;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /setwarp [name]} creating a warp or opening the warp creation workflow.
 */
public class SetWarpCommand extends ServerOSCommand {

    private final WarpService warpService;
    private final WarpTeleportService teleportService;
    private final WarpCreationPrompt creationPrompt;

    public SetWarpCommand(ServerOSPlugin plugin, WarpService warpService, WarpTeleportService teleportService, WarpCreationPrompt creationPrompt) {
        super(plugin, "setwarp", "Create a new server warp at your location", "/setwarp [name]", List.of("createwarp"), "serveros.warps.create", true);
        this.warpService = Objects.requireNonNull(warpService, "warpService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.creationPrompt = Objects.requireNonNull(creationPrompt, "creationPrompt cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            creationPrompt.startPrompt(player);
            return true;
        }

        String warpName = context.getArg(0, "");

        warpService.createWarp(
                player,
                warpName,
                "",
                Material.ENDER_PEARL,
                player.getLocation(),
                WarpAccessType.PUBLIC,
                null
        ).thenAccept(result -> {
            switch (result) {
                case SUCCESS -> {
                    teleportService.playSound(player, "warp-created", Sound.BLOCK_NOTE_BLOCK_BELL);
                    context.reply("warps.created-success", PlaceholderRegistry.of("warp", warpName));
                }
                case DUPLICATE_NAME -> context.reply("warps.duplicate-name", PlaceholderRegistry.of("warp", warpName));
                case NAME_TOO_LONG -> context.reply("warps.name-too-long", PlaceholderRegistry.of("max", warpService.getMaxNameLength()));
                case INVALID_NAME -> context.reply("warps.invalid-name");
                case LIMIT_REACHED -> context.reply("warps.limit-reached", PlaceholderRegistry.of("limit", warpService.getMaxWarps(player)));
                case UNSAFE_DESTINATION -> context.reply("warps.invalid-location");
                default -> context.reply("warps.storage-error");
            }
        });

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        return Collections.emptyList();
    }
}
