package net.serveros.core.util;

import org.bukkit.Location;
import org.bukkit.Server;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.Locale;

/**
 * Modern, fail-safe sound parser and dispatcher supporting Paper 26.2 and Spigot.
 * Safely handles uninitialized registries, unknown sound names, and offline players.
 */
public final class SoundUtils {

    private SoundUtils() {}

    /**
     * Parses a string sound name safely into a Bukkit Sound enum.
     *
     * @param soundName Raw sound name (e.g. "BLOCK_NOTE_BLOCK_PLING", "ui.button.click")
     * @return Sound constant or null if invalid or unresolvable
     */
    @SuppressWarnings({"deprecation", "removal"})
    public static Sound parseSound(String soundName) {
        if (soundName == null || soundName.isBlank()) {
            return null;
        }
        String normalized = soundName.trim().toUpperCase(Locale.ROOT).replace('.', '_');
        try {
            return Sound.valueOf(normalized);
        } catch (Throwable ignored) {
            return null;
        }
    }

    /**
     * Plays a named sound to a player with volume and pitch.
     *
     * @param player    Target player
     * @param soundName Sound identifier
     * @param volume    Sound volume (default 1.0f)
     * @param pitch     Sound pitch (default 1.0f)
     */
    public static void playSound(Player player, String soundName, float volume, float pitch) {
        if (player == null || !player.isOnline()) return;
        Sound sound = parseSound(soundName);
        if (sound != null) {
            playSound(player, sound, volume, pitch);
        }
    }

    /**
     * Plays a Bukkit sound constant to a player with volume and pitch.
     *
     * @param player Target player
     * @param sound  Sound constant
     * @param volume Sound volume
     * @param pitch  Sound pitch
     */
    public static void playSound(Player player, Sound sound, float volume, float pitch) {
        if (player == null || !player.isOnline() || sound == null) return;
        try {
            player.playSound(player.getLocation(), sound, volume, pitch);
        } catch (Throwable ignored) {}
    }

    /**
     * Plays a named sound at a specific world location.
     *
     * @param location  Target location
     * @param soundName Sound identifier
     * @param volume    Sound volume
     * @param pitch     Sound pitch
     */
    public static void playSound(Location location, String soundName, float volume, float pitch) {
        if (location == null || location.getWorld() == null) return;
        Sound sound = parseSound(soundName);
        if (sound != null) {
            try {
                location.getWorld().playSound(location, sound, volume, pitch);
            } catch (Throwable ignored) {}
        }
    }

    /**
     * Broadcasts a named sound to all online players on the server.
     *
     * @param server    Server instance
     * @param soundName Sound identifier
     * @param volume    Sound volume
     * @param pitch     Sound pitch
     */
    public static void broadcastSound(Server server, String soundName, float volume, float pitch) {
        if (server == null) return;
        Sound sound = parseSound(soundName);
        if (sound == null) return;
        for (Player player : server.getOnlinePlayers()) {
            playSound(player, sound, volume, pitch);
        }
    }
}
