package net.serveros.modules.homes.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.homes.gui.HomesGui;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.service.HomeService;
import net.serveros.modules.homes.service.HomeTeleportService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Command handler for {@code /home [name]} and admin {@code /home <player> <name>}.
 */
public class HomeCommand extends ServerOSCommand {

    private final HomeService homeService;
    private final HomeTeleportService teleportService;
    private final HomesGui homesGui;

    public HomeCommand(ServerOSPlugin plugin, HomeService homeService, HomeTeleportService teleportService, HomesGui homesGui) {
        super(plugin, "home", "Teleport to a personal home or open the homes menu", "/home [name] or /home <player> <name>", List.of(), "serveros.homes.teleport", true);
        this.homeService = Objects.requireNonNull(homeService, "homeService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
        this.homesGui = Objects.requireNonNull(homesGui, "homesGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        // /home -> Open Homes GUI
        if (context.getArgCount() == 0) {
            homesGui.open(player, player.getUniqueId(), 0);
            return true;
        }

        // /home <name> -> Teleport to own home
        if (context.getArgCount() == 1) {
            String homeName = context.getArg(0, "");
            homeService.getHome(player.getUniqueId(), homeName).thenAccept(optHome -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (optHome.isPresent()) {
                        teleportService.startTeleport(player, optHome.get());
                    } else {
                        context.reply("homes.not-found", PlaceholderRegistry.of("home", homeName));
                    }
                });
            });
            return true;
        }

        // /home <player> <name> -> Admin teleport to another player's home
        if (context.getArgCount() >= 2) {
            if (!context.hasPermission("serveros.homes.admin.teleport")) {
                context.reply("general.no-permission");
                return true;
            }

            String targetName = context.getArg(0, "");
            String homeName = context.getArg(1, "");

            @SuppressWarnings("deprecation")
            OfflinePlayer targetPlayer = plugin.getServer().getOfflinePlayer(targetName);
            UUID targetUuid = targetPlayer.getUniqueId();

            homeService.getHome(targetUuid, homeName).thenAccept(optHome -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (optHome.isPresent()) {
                        teleportService.startTeleport(player, optHome.get());
                    } else {
                        context.reply("homes.not-found", PlaceholderRegistry.of("home", homeName));
                    }
                });
            });
            return true;
        }

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (!context.isPlayer()) {
            return Collections.emptyList();
        }

        Player player = context.getPlayer();

        if (context.getArgCount() == 1) {
            String search = context.getArg(0, "").toLowerCase();
            List<String> suggestions = new ArrayList<>();

            // Add own homes
            homeService.getHomes(player.getUniqueId()).thenAccept(homes -> {
                for (Home h : homes.values()) {
                    if (h.name().toLowerCase().startsWith(search)) {
                        suggestions.add(h.name());
                    }
                }
            }).join();

            // If admin, also suggest online player names
            if (context.hasPermission("serveros.homes.admin.teleport")) {
                for (Player p : plugin.getServer().getOnlinePlayers()) {
                    if (p.getName().toLowerCase().startsWith(search)) {
                        suggestions.add(p.getName());
                    }
                }
            }

            return suggestions;
        }

        if (context.getArgCount() == 2 && context.hasPermission("serveros.homes.admin.teleport")) {
            String targetName = context.getArg(0, "");
            String search = context.getArg(1, "").toLowerCase();

            @SuppressWarnings("deprecation")
            OfflinePlayer target = plugin.getServer().getOfflinePlayer(targetName);
            List<String> suggestions = new ArrayList<>();

            homeService.getHomes(target.getUniqueId()).thenAccept(homes -> {
                for (Home h : homes.values()) {
                    if (h.name().toLowerCase().startsWith(search)) {
                        suggestions.add(h.name());
                    }
                }
            }).join();

            return suggestions;
        }

        return Collections.emptyList();
    }
}
