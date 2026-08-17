package net.serveros.modules.homes.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.homes.gui.HomesGui;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeResult;
import net.serveros.modules.homes.service.HomeService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Command handler for {@code /delhome [name]} and admin {@code /delhome <player> <name>}.
 */
public class DelHomeCommand extends ServerOSCommand {

    private final HomeService homeService;
    private final HomesGui homesGui;

    public DelHomeCommand(ServerOSPlugin plugin, HomeService homeService, HomesGui homesGui) {
        super(plugin, "delhome", "Delete a personal home", "/delhome [name] or /delhome <player> <name>", List.of("deletehome", "remhome"), "serveros.homes.delete", true);
        this.homeService = Objects.requireNonNull(homeService, "homeService cannot be null");
        this.homesGui = Objects.requireNonNull(homesGui, "homesGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        // /delhome -> Open Homes GUI
        if (context.getArgCount() == 0) {
            homesGui.open(player, player.getUniqueId(), 0);
            return true;
        }

        // /delhome <name> -> Delete own home directly
        if (context.getArgCount() == 1) {
            String homeName = context.getArg(0, "");
            homeService.deleteHome(player.getUniqueId(), homeName).thenAccept(result -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (result == HomeResult.SUCCESS) {
                        context.reply("homes.deleted-success", PlaceholderRegistry.of("home", homeName));
                    } else {
                        context.reply("homes.not-found", PlaceholderRegistry.of("home", homeName));
                    }
                });
            });
            return true;
        }

        // /delhome <player> <name> -> Admin delete home for target
        if (context.getArgCount() >= 2) {
            if (!context.hasPermission("serveros.homes.admin.delete")) {
                context.reply("general.no-permission");
                return true;
            }

            String targetName = context.getArg(0, "");
            String homeName = context.getArg(1, "");

            @SuppressWarnings("deprecation")
            OfflinePlayer targetPlayer = plugin.getServer().getOfflinePlayer(targetName);
            UUID targetUuid = targetPlayer.getUniqueId();

            homeService.deleteHome(targetUuid, homeName).thenAccept(result -> {
                plugin.getServer().getScheduler().runTask(plugin, () -> {
                    if (result == HomeResult.SUCCESS) {
                        context.reply("homes.admin.deleted-success",
                                PlaceholderRegistry.of("player", targetName),
                                PlaceholderRegistry.of("home", homeName)
                        );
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

            homeService.getHomes(player.getUniqueId()).thenAccept(homes -> {
                for (Home h : homes.values()) {
                    if (h.name().toLowerCase().startsWith(search)) {
                        suggestions.add(h.name());
                    }
                }
            }).join();

            if (context.hasPermission("serveros.homes.admin.delete")) {
                for (Player p : plugin.getServer().getOnlinePlayers()) {
                    if (p.getName().toLowerCase().startsWith(search)) {
                        suggestions.add(p.getName());
                    }
                }
            }

            return suggestions;
        }

        if (context.getArgCount() == 2 && context.hasPermission("serveros.homes.admin.delete")) {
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
