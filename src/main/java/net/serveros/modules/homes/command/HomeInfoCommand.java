package net.serveros.modules.homes.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.homes.model.Home;
import net.serveros.modules.homes.model.HomeStatus;
import net.serveros.modules.homes.service.HomeService;
import net.serveros.modules.homes.service.HomeTeleportService;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * Command handler for {@code /homeinfo <name> [player]} displaying detailed home metadata.
 */
public class HomeInfoCommand extends ServerOSCommand {

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

    private final HomeService homeService;
    private final HomeTeleportService teleportService;

    public HomeInfoCommand(ServerOSPlugin plugin, HomeService homeService, HomeTeleportService teleportService) {
        super(plugin, "homeinfo", "Display detailed information for a home", "/homeinfo <name> [player]", List.of("hinfo"), "serveros.homes.info", false);
        this.homeService = Objects.requireNonNull(homeService, "homeService cannot be null");
        this.teleportService = Objects.requireNonNull(teleportService, "teleportService cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        if (context.getArgCount() == 0) {
            context.reply("general.invalid-arguments", PlaceholderRegistry.of("usage", getUsage()));
            return true;
        }

        String homeName = context.getArg(0, "");
        UUID targetUuid;
        String targetOwnerName;

        if (context.getArgCount() >= 2) {
            if (!context.hasPermission("serveros.homes.admin.view")) {
                context.reply("general.no-permission");
                return true;
            }

            String targetName = context.getArg(1, "");
            @SuppressWarnings("deprecation")
            OfflinePlayer targetPlayer = plugin.getServer().getOfflinePlayer(targetName);
            targetUuid = targetPlayer.getUniqueId();
            targetOwnerName = targetName;
        } else {
            if (!context.isPlayer()) {
                context.reply("general.player-only");
                return true;
            }
            targetUuid = context.getPlayer().getUniqueId();
            targetOwnerName = context.getPlayer().getName();
        }

        homeService.getHome(targetUuid, homeName).thenAccept(optHome -> {
            plugin.getServer().getScheduler().runTask(plugin, () -> {
                if (optHome.isEmpty()) {
                    context.reply("homes.not-found", PlaceholderRegistry.of("home", homeName));
                    return;
                }

                Home home = optHome.get();
                HomeStatus status = teleportService.checkDestinationSafety(home);

                String statusFormatted;
                if (status == HomeStatus.SAFE) {
                    statusFormatted = "<green>Safe (Ready)</green>";
                } else if (status == HomeStatus.WORLD_UNAVAILABLE) {
                    statusFormatted = "<red>World Unavailable (" + home.worldUuid() + ")</red>";
                } else {
                    statusFormatted = "<gold>Hazardous: " + status.name() + "</gold>";
                }

                context.replyRaw("<dark_gray>==================== [ <gradient:#00c6ff:#0072ff><bold>Home: " + home.name() + "</bold></gradient> ] ====================</dark_gray>");
                context.replyRaw("<gray>• Owner: <white>" + targetOwnerName + "</white></gray>");
                context.replyRaw("<gray>• World: <white>" + home.worldName() + "</white> <dark_gray>(" + home.worldUuid() + ")</dark_gray></gray>");
                context.replyRaw(String.format("<gray>• Coordinates: <white>X: %.2f, Y: %.2f, Z: %.2f</white></gray>", home.x(), home.y(), home.z()));
                context.replyRaw(String.format("<gray>• Rotation: <white>Yaw: %.1f, Pitch: %.1f</white></gray>", home.yaw(), home.pitch()));
                context.replyRaw("<gray>• Created: <white>" + DATE_FORMAT.format(new Date(home.createdAt())) + "</white></gray>");
                context.replyRaw("<gray>• Status: " + statusFormatted + "</gray>");
                context.replyRaw("<dark_gray>========================================================================</dark_gray>");
            });
        });

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (!context.isPlayer()) {
            return Collections.emptyList();
        }

        if (context.getArgCount() == 1) {
            String search = context.getArg(0, "").toLowerCase();
            List<String> suggestions = new ArrayList<>();

            homeService.getHomes(context.getPlayer().getUniqueId()).thenAccept(homes -> {
                for (Home h : homes.values()) {
                    if (h.name().toLowerCase().startsWith(search)) {
                        suggestions.add(h.name());
                    }
                }
            }).join();

            return suggestions;
        }

        if (context.getArgCount() == 2 && context.hasPermission("serveros.homes.admin.view")) {
            String search = context.getArg(1, "").toLowerCase();
            return plugin.getServer().getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(search))
                    .toList();
        }

        return Collections.emptyList();
    }
}
