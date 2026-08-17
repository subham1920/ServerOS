package net.serveros.modules.utilities.model;

import org.bukkit.GameRule;

import java.util.Objects;

/**
 * Type-safe descriptor and adapter for Bukkit/Paper GameRules.
 *
 * @param <T> The value type (typically Boolean or Integer)
 */
public record TypedGameRule<T>(
        GameRule<T> rule,
        String name,
        Class<T> type,
        String category,
        String description
) {

    public TypedGameRule {
        Objects.requireNonNull(name, "name cannot be null");
        Objects.requireNonNull(type, "type cannot be null");
        Objects.requireNonNull(category, "category cannot be null");
        Objects.requireNonNull(description, "description cannot be null");
    }

    public boolean isBoolean() {
        return type == Boolean.class;
    }

    public boolean isInteger() {
        return type == Integer.class;
    }
}
