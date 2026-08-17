package net.serveros.core.message;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry for creating and resolving MiniMessage tags and placeholders.
 */
public class PlaceholderRegistry {

    private final Map<String, String> globalStringPlaceholders = new ConcurrentHashMap<>();
    private final Map<String, Component> globalComponentPlaceholders = new ConcurrentHashMap<>();

    public void setGlobal(String key, String value) {
        globalStringPlaceholders.put(key, value);
    }

    public void setGlobal(String key, Component component) {
        globalComponentPlaceholders.put(key, component);
    }

    public void removeGlobal(String key) {
        globalStringPlaceholders.remove(key);
        globalComponentPlaceholders.remove(key);
    }

    /**
     * Builds TagResolvers including global placeholders and any custom resolvers.
     *
     * @param customResolvers Optional custom tag resolvers
     * @return Aggregated TagResolver
     */
    public TagResolver buildResolver(TagResolver... customResolvers) {
        List<TagResolver> resolvers = new ArrayList<>();

        for (Map.Entry<String, String> entry : globalStringPlaceholders.entrySet()) {
            resolvers.add(Placeholder.parsed(entry.getKey(), entry.getValue()));
        }

        for (Map.Entry<String, Component> entry : globalComponentPlaceholders.entrySet()) {
            resolvers.add(Placeholder.component(entry.getKey(), entry.getValue()));
        }

        if (customResolvers != null) {
            for (TagResolver resolver : customResolvers) {
                if (resolver != null) {
                    resolvers.add(resolver);
                }
            }
        }

        return TagResolver.resolver(resolvers);
    }

    public static TagResolver of(String key, String value) {
        return Placeholder.parsed(key, value == null ? "" : value);
    }

    public static TagResolver of(String key, Component component) {
        return Placeholder.component(key, component == null ? Component.empty() : component);
    }

    public static TagResolver of(String key, Number number) {
        return Placeholder.parsed(key, number == null ? "0" : String.valueOf(number));
    }
}
