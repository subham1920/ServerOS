package net.serveros.modules.playergui.model;

import java.util.Locale;

/**
 * Behavior when a feature module associated with a hub button is disabled or unavailable.
 */
public enum DisabledFeatureBehavior {
    /**
     * Completely hide the button and leave the slot empty or filled with background pane.
     */
    HIDE,

    /**
     * Render the button as a grayed-out disabled item with a tooltip indicating unavailability.
     */
    GRAY_OUT;

    public static DisabledFeatureBehavior fromString(String value) {
        if (value == null || value.isBlank()) {
            return GRAY_OUT;
        }
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT).replace('-', '_'));
        } catch (IllegalArgumentException e) {
            return GRAY_OUT;
        }
    }
}
