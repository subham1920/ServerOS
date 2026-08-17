package net.serveros.modules.homes.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.homes.gui.HomeCreationPrompt;
import net.serveros.modules.homes.service.HomeService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Command handler for {@code /sethome [name]} and admin {@code /sethome <player> <name>}.
 */
public class SetHomeCommand extends ServerOSCommand {

    private final HomeService homeService;
    private final HomeCreationPrompt creationPrompt;

    public SetHomeCommand(ServerOSPlugin plugin, HomeService homeService, HomeCreationPrompt creationPrompt) {
        super(plugin, "sethome", "Create a new home at your current location", "/sethome [name] or /sethome <player> <name>", List.of(), "serveros.homes.sethome", true);
        this.homeService = Objects.requireNonNull(homeService, "homeService cannot be null");
        this.creationPrompt = Objects.requireNonNull(creationPrompt, "creationPrompt cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        // /sethome -> Open interactive chat creation prompt
        if (context.getArgCount() == 0) {
            creationPrompt.startPrompt(player);
            return true;
        }

        // /sethome <name> -> Create home at player location
        if (context.getArgCount() == 1) {
            String name = context.getArg(0, "");
            homeService.setHome(player, name, player.getLocation()).thenAccept(result -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    switch (result) {
                        case SUCCESS -> context.reply("homes.created-success", PlaceholderRegistry.of("home", name));
                        case DUPLICATE_NAME -> context.reply("homes.duplicate-name", PlaceholderRegistry.of("home", name));
                        case NAME_TOO_LONG -> context.reply("homes.name-too-long", PlaceholderRegistry.of("max", homeService.getMaxNameLength()));
                        case INVALID_NAME -> context.reply("homes.invalid-name");
                        case LIMIT_REACHED -> {
                            int max = homeService.getMaxHomes(player);
                            context.reply("homes.limit-reached", PlaceholderRegistry.of("limit", max == Integer.MAX_VALUE ? "Unlimited" : String.valueOf(max)));
                        }
                        case INVALID_LOCATION -> context.reply("homes.invalid-location");
                        case STORAGE_ERROR -> context.reply("homes.storage-error");
                    }
                });
            });
            return true;
        }

        // /sethome <player> <name> -> Admin set home for target
        if (context.getArgCount() >= 2) {
            if (!context.hasPermission("serveros.homes.admin.set")) {
                context.reply("general.no-permission");
                return true;
            }

            String targetName = context.getArg(0, "");
            String homeName = context.getArg(1, "");

            @SuppressWarnings("deprecation")
            OfflinePlayer targetPlayer = plugin.getServer().getOfflinePlayer(targetName);
            UUID targetUuid = targetPlayer.getUniqueId();

            homeService.setHomeAdmin(targetUuid, homeName, player.getLocation()).thenAccept(result -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (result.isSuccess()) {
                        context.reply("homes.admin.created-success",
                                PlaceholderRegistry.of("player", targetName),
                                PlaceholderRegistry.of("home", homeName)
                        );
                    } else {
                        context.reply("homes.storage-error");
                    }
                });
            });
            return true;
        }

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() == 1 && context.hasPermission("serveros.homes.admin.set")) {
            String search = context.getArg(0, "").toLowerCase();
            return plugin.getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(search))
                    .toList();
        }
        return Collections.emptyList();
    }
}
