package net.serveros.modules.tablist.adapter;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Interface isolating platform-specific player list capabilities.
 */
public interface TablistPlatformAdapter {

    /**
     * Sets the formatted display name of the player in the tablist.
     */
    void setPlayerListName(Player player, Component name);

    /**
     * Sets the native player list order index for client-side sorting.
     */
    void setPlayerListOrder(Player player, int order);

    /**
     * Sends the tablist header and footer components to the player.
     */
    void sendHeaderAndFooter(Player player, Component header, Component footer);

    /**
     * Returns the player's connection ping in milliseconds.
     */
    int getPing(Player player);
}
