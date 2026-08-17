package net.serveros.modules.tablist.adapter;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Paper 26.2 native adapter utilizing direct Adventure and PlayerListOrder APIs.
 */
public class PaperTablistAdapter implements TablistPlatformAdapter {

    @Override
    public void setPlayerListName(Player player, Component name) {
        if (player == null || !player.isOnline()) return;
        player.playerListName(name);
    }

    @Override
    public void setPlayerListOrder(Player player, int order) {
        if (player == null || !player.isOnline()) return;
        try {
            player.setPlayerListOrder(Math.max(0, order));
        } catch (Throwable ignored) {
            // Safe fallback if running on platform without playerListOrder API
        }
    }

    @Override
    public void sendHeaderAndFooter(Player player, Component header, Component footer) {
        if (player == null || !player.isOnline()) return;
        player.sendPlayerListHeaderAndFooter(
                header != null ? header : Component.empty(),
                footer != null ? footer : Component.empty()
        );
    }

    @Override
    public int getPing(Player player) {
        if (player == null || !player.isOnline()) return 0;
        return player.getPing();
    }
}
