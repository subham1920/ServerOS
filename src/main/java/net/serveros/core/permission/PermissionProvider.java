package net.serveros.core.permission;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * Contract for checking permissions and retrieving group/prefix metadata.
 */
public interface PermissionProvider {

    /**
     * Checks if a command sender has the specified permission.
     *
     * @param sender     Command sender
     * @param permission Permission node
     * @return true if permitted
     */
    boolean hasPermission(CommandSender sender, String permission);

    /**
     * Gets the primary group of a player.
     *
     * @param player Target player
     * @return Primary group name or "default"
     */
    String getPrimaryGroup(Player player);

    /**
     * Gets the chat prefix of a player.
     *
     * @param player Target player
     * @return Prefix string or empty string
     */
    String getPrefix(Player player);

    /**
     * Gets the chat suffix of a player.
     *
     * @param player Target player
     * @return Suffix string or empty string
     */
    String getSuffix(Player player);

    /**
     * Gets the provider name (e.g. "LuckPerms", "Internal").
     *
     * @return Name of the provider
     */
    String getName();
}
