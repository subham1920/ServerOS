package net.serveros.modules.playergui.service;

import net.serveros.modules.playergui.model.PlayerHubSection;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Extensible registry managing registered sections in the ServerOS Player Hub.
 */
public class PlayerHubSectionRegistry {

    private final Map<String, PlayerHubSection> sections = new ConcurrentHashMap<>();

    public void registerSection(PlayerHubSection section) {
        Objects.requireNonNull(section, "section cannot be null");
        sections.put(section.id().toLowerCase(Locale.ROOT), section);
    }

    public void unregisterSection(String id) {
        if (id != null) {
            sections.remove(id.toLowerCase(Locale.ROOT));
        }
    }

    public Optional<PlayerHubSection> getSection(String id) {
        if (id == null) return Optional.empty();
        return Optional.ofNullable(sections.get(id.toLowerCase(Locale.ROOT)));
    }

    public Collection<PlayerHubSection> getAllSections() {
        return Collections.unmodifiableCollection(sections.values());
    }

    public void clear() {
        sections.clear();
    }
}
