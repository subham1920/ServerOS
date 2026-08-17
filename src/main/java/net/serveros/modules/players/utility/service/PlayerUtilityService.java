package net.serveros.modules.players.utility.service;

import net.serveros.ServerOSPlugin;
import net.serveros.core.config.ConfigFile;
import net.serveros.core.message.PlaceholderRegistry;
import net.serveros.modules.players.profile.model.PlayerProfile;
import net.serveros.modules.players.profile.service.PlayerProfileService;
import net.serveros.modules.players.utility.model.SpeedType;
import org.bukkit.Sound;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service providing core player utilities: heal, feed, fly, godmode, speed adjustments, and fire management.
 */
public class PlayerUtilityService {

    private final ServerOSPlugin plugin;
    private final PlayerProfileService profileService;
    private final Set<UUID> godModePlayers = ConcurrentHashMap.newKeySet();

    public PlayerUtilityService(ServerOSPlugin plugin, PlayerProfileService profileService) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        this.profileService = Objects.requireNonNull(profileService, "profileService cannot be null");
    }

    public void heal(Player target) {
        Objects.requireNonNull(target, "target cannot be null");

        AttributeInstance maxHealthAttr = target.getAttribute(Attribute.MAX_HEALTH);
        double maxHealth = (maxHealthAttr != null) ? maxHealthAttr.getValue() : 20.0;

        target.setHealth(maxHealth);
        target.setFoodLevel(20);
        target.setSaturation(20.0f);
        target.setFireTicks(0);

        // Remove negative potion effects
        for (PotionEffect effect : target.getActivePotionEffects()) {
            PotionEffectType type = effect.getType();
            if (isNegativeEffect(type)) {
                target.removePotionEffect(type);
            }
        }

        playSound(target, "player-healed", "ENTITY_EXPERIENCE_ORB_PICKUP");
    }

    public void feed(Player target) {
        Objects.requireNonNull(target, "target cannot be null");
        target.setFoodLevel(20);
        target.setSaturation(20.0f);
        playSound(target, "utility-toggled", "ENTITY_GENERIC_EAT");
    }

    public boolean toggleFly(Player target) {
        boolean newState = !target.getAllowFlight();
        setFly(target, newState);
        return newState;
    }

    public void setFly(Player target, boolean enabled) {
        Objects.requireNonNull(target, "target cannot be null");
        target.setAllowFlight(enabled);
        if (!enabled) {
            target.setFlying(false);
        }
        playSound(target, "utility-toggled", "UI_BUTTON_CLICK");

        // Save persistent profile state
        profileService.loadProfile(target.getUniqueId()).thenAccept(opt -> {
            opt.ifPresent(profile -> profileService.updateProfile(profile.withFlags(profile.godMode(), enabled)));
        });
    }

    public boolean toggleGodMode(Player target) {
        UUID uuid = target.getUniqueId();
        boolean newState;
        if (godModePlayers.contains(uuid)) {
            godModePlayers.remove(uuid);
            newState = false;
        } else {
            godModePlayers.add(uuid);
            newState = true;
        }

        playSound(target, "utility-toggled", "UI_BUTTON_CLICK");

        profileService.loadProfile(uuid).thenAccept(opt -> {
            opt.ifPresent(profile -> profileService.updateProfile(profile.withFlags(newState, profile.flyMode())));
        });

        return newState;
    }

    public void setGodMode(Player target, boolean enabled) {
        UUID uuid = target.getUniqueId();
        if (enabled) {
            godModePlayers.add(uuid);
        } else {
            godModePlayers.remove(uuid);
        }
        profileService.loadProfile(uuid).thenAccept(opt -> {
            opt.ifPresent(profile -> profileService.updateProfile(profile.withFlags(enabled, profile.flyMode())));
        });
    }

    public boolean isGodMode(UUID uuid) {
        return godModePlayers.contains(uuid);
    }

    public boolean setSpeed(Player target, SpeedType type, int speed1To10) {
        if (speed1To10 < 1 || speed1To10 > 10) {
            return false;
        }

        float bukkitSpeed = (float) speed1To10 / 10.0f;

        if (type == SpeedType.WALK) {
            target.setWalkSpeed(bukkitSpeed);
        } else {
            target.setFlySpeed(bukkitSpeed);
        }

        playSound(target, "utility-toggled", "UI_BUTTON_CLICK");
        return true;
    }

    public void burn(Player target, int seconds) {
        Objects.requireNonNull(target, "target cannot be null");
        target.setFireTicks(Math.max(1, seconds) * 20);
    }

    public void extinguish(Player target) {
        Objects.requireNonNull(target, "target cannot be null");
        target.setFireTicks(0);
    }

    private boolean isNegativeEffect(PotionEffectType type) {
        return type == PotionEffectType.POISON ||
                type == PotionEffectType.WITHER ||
                type == PotionEffectType.SLOWNESS ||
                type == PotionEffectType.MINING_FATIGUE ||
                type == PotionEffectType.NAUSEA ||
                type == PotionEffectType.BLINDNESS ||
                type == PotionEffectType.HUNGER ||
                type == PotionEffectType.WEAKNESS ||
                type == PotionEffectType.LEVITATION ||
                type == PotionEffectType.UNLUCK ||
                type == PotionEffectType.BAD_OMEN ||
                type == PotionEffectType.DARKNESS;
    }

    @SuppressWarnings({"deprecation", "removal"})
    private void playSound(Player player, String configKey, String defaultSoundName) {
        if (player == null || !player.isOnline()) return;
        if (plugin.getConfigurationService() == null) return;
        ConfigFile config = plugin.getConfigurationService().getModuleConfig("player-management");
        boolean enabled = config == null || config.getBoolean("player-management.notifications.sounds." + configKey + ".enabled", true);
        if (!enabled) return;

        try {
            String soundName = (config != null) ? config.getString("player-management.notifications.sounds." + configKey + ".sound", defaultSoundName) : defaultSoundName;
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
        } catch (Throwable ignored) {
        }
    }

    public void shutdown() {
        godModePlayers.clear();
    }
}
