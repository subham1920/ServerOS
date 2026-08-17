package net.serveros.modules.players.command;

import net.serveros.ServerOSPlugin;
import net.serveros.core.command.CommandContext;
import net.serveros.core.command.ServerOSCommand;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.gui.PunishmentHistoryGui;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Command handler for {@code /history [player]} opening punishment history audit GUI.
 */
public class HistoryCommand extends ServerOSCommand {

    private final PlayerProfileService profileService;
    private final PunishmentHistoryGui historyGui;

    public HistoryCommand(ServerOSPlugin plugin, PlayerProfileService profileService, PunishmentHistoryGui historyGui) {
        super(plugin, "history", "View complete punishment history for a player", "/history [player]", List.of("phistory"), "serveros.players.history", true);
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
        this.historyGui = Objects.requireNonNull(historyGui, "historyGui cannot be null");
    }

    @Override
    protected boolean handle(CommandContext context) {
        Player player = context.getPlayer();

        if (context.getArgCount() == 0) {
            historyGui.open(player, player.getUniqueId(), player.getName(), 0);
            return true;
        }

        String targetName = context.getArg(0, "");
        profileService.resolveTargetUuid(targetName).thenAccept(optUuid -> {
            if (optUuid.isEmpty()) {
                context.reply("players.not-found", PlaceholderRegistry.of("target", targetName));
                return;
            }

            plugin.getServer().getScheduler().runTask(plugin, () -> historyGui.open(player, optUuid.get(), targetName, 0));
        });

        return true;
    }

    @Override
    protected List<String> handleTabComplete(CommandContext context) {
        if (context.getArgCount() != 1) {
            return Collections.emptyList();
        }
        String search = context.getArg(0, "").toLowerCase();
        return getPlugin().getServer().getOnlinePlayers().stream()
                .map(Player::getName)
                .filter(name -> name.toLowerCase().startsWith(search))
                .toList();
    }
}
