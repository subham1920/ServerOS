package net.serveros.modules.playergui.model;

import net.serveros.core.config.ConfigFile;

import java.util.Objects;

/**
 * Immutable configuration snapshot for the ServerOS Player GUI module.
 */
public record PlayerHubConfig(
        boolean enabled,
        String hubTitle,
        int hubRows,
        DisabledFeatureBehavior disabledFeatureBehavior,
        String profileTitle,
        String rankInfoTitle,
        String preferencesTitle,
        String serverInfoTitle,
        String tpaHubTitle,
        boolean soundOpenEnabled,
        String soundOpen,
        boolean soundClickEnabled,
        String soundClick,
        boolean soundToggleEnabled,
        String soundToggle,
        boolean soundDisabledEnabled,
        String soundDisabled,
        boolean soundBackEnabled,
        String soundBack
) {
    public static PlayerHubConfig loadFrom(ConfigFile config) {
        if (config == null) {
            return defaultValues();
        }

        boolean enabled = config.getBoolean("player-gui.enabled", true);
        String hubTitle = config.getString("player-gui.hub.title", "<gradient:#00c6ff:#0072ff><bold>ServerOS Player Hub</bold></gradient>");
        int hubRows = Math.clamp(config.getInt("player-gui.hub.rows", 5), 1, 6);
        DisabledFeatureBehavior disabledBehavior = DisabledFeatureBehavior.fromString(
                config.getString("player-gui.hub.disabled-feature-behavior", "GRAY_OUT")
        );

        String profileTitle = config.getString("player-gui.profile.title", "<gradient:#00c6ff:#0072ff><bold>My Profile</bold></gradient>");
        String rankInfoTitle = config.getString("player-gui.rank-info.title", "<gradient:#00c6ff:#0072ff><bold>My Rank & Permissions</bold></gradient>");
        String preferencesTitle = config.getString("player-gui.preferences.title", "<gradient:#00c6ff:#0072ff><bold>Player Preferences</bold></gradient>");
        String serverInfoTitle = config.getString("player-gui.server-info.title", "<gradient:#00c6ff:#0072ff><bold>Server Information</bold></gradient>");
        String tpaHubTitle = config.getString("player-gui.tpa-hub.title", "<gradient:#00c6ff:#0072ff><bold>Teleport Requests</bold></gradient>");

        boolean soundOpenEnabled = config.getBoolean("player-gui.sounds.open-menu.enabled", true);
        String soundOpen = config.getString("player-gui.sounds.open-menu.sound", "UI_BUTTON_CLICK");

        boolean soundClickEnabled = config.getBoolean("player-gui.sounds.click.enabled", true);
        String soundClick = config.getString("player-gui.sounds.click.sound", "UI_BUTTON_CLICK");

        boolean soundToggleEnabled = config.getBoolean("player-gui.sounds.toggle-success.enabled", true);
        String soundToggle = config.getString("player-gui.sounds.toggle-success.sound", "ENTITY_EXPERIENCE_ORB_PICKUP");

        boolean soundDisabledEnabled = config.getBoolean("player-gui.sounds.feature-disabled.enabled", true);
        String soundDisabled = config.getString("player-gui.sounds.feature-disabled.sound", "ENTITY_VILLAGER_NO");

        boolean soundBackEnabled = config.getBoolean("player-gui.sounds.back.enabled", true);
        String soundBack = config.getString("player-gui.sounds.back.sound", "UI_BUTTON_CLICK");

        return new PlayerHubConfig(
                enabled,
                hubTitle,
                hubRows,
                disabledBehavior,
                profileTitle,
                rankInfoTitle,
                preferencesTitle,
                serverInfoTitle,
                tpaHubTitle,
                soundOpenEnabled,
                soundOpen,
                soundClickEnabled,
                soundClick,
                soundToggleEnabled,
                soundToggle,
                soundDisabledEnabled,
                soundDisabled,
                soundBackEnabled,
                soundBack
        );
    }

    public static PlayerHubConfig defaultValues() {
        return new PlayerHubConfig(
                true,
                "<gradient:#00c6ff:#0072ff><bold>ServerOS Player Hub</bold></gradient>",
                5,
                DisabledFeatureBehavior.GRAY_OUT,
                "<gradient:#00c6ff:#0072ff><bold>My Profile</bold></gradient>",
                "<gradient:#00c6ff:#0072ff><bold>My Rank & Permissions</bold></gradient>",
                "<gradient:#00c6ff:#0072ff><bold>Player Preferences</bold></gradient>",
                "<gradient:#00c6ff:#0072ff><bold>Server Information</bold></gradient>",
                "<gradient:#00c6ff:#0072ff><bold>Teleport Requests</bold></gradient>",
                true,
                "UI_BUTTON_CLICK",
                true,
                "UI_BUTTON_CLICK",
                true,
                "ENTITY_EXPERIENCE_ORB_PICKUP",
                true,
                "ENTITY_VILLAGER_NO",
                true,
                "UI_BUTTON_CLICK"
        );
    }
}
