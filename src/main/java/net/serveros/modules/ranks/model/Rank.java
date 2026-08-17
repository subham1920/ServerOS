package net.serveros.modules.ranks.model;

import java.util.*;

/**
 * Immutable domain record representing an internal ServerOS rank.
 */
public record Rank(
        String id,
        String displayName,
        String prefix,
        String suffix,
        int weight,
        String color,
        Set<String> parents,
        Map<String, Boolean> permissions,
        boolean isDefault,
        long createdTimestamp,
        long lastModifiedTimestamp
) {

    public Rank {
        Objects.requireNonNull(id, "id cannot be null");
        id = id.toLowerCase(Locale.ROOT).trim();
        displayName = displayName != null ? displayName : id;
        prefix = prefix != null ? prefix : "";
        suffix = suffix != null ? suffix : "";
        color = color != null ? color : "<white>";
        parents = parents != null ? Collections.unmodifiableSet(new LinkedHashSet<>(parents)) : Collections.emptySet();
        permissions = permissions != null ? Collections.unmodifiableMap(new LinkedHashMap<>(permissions)) : Collections.emptyMap();
    }

    public static Rank createDefault() {
        return new Rank(
                "default",
                "Default",
                "<gray>[Member]</gray> ",
                "",
                0,
                "<gray>",
                Collections.emptySet(),
                Map.of(
                        "serveros.homes.use", true,
                        "serveros.tpa.use", true,
                        "serveros.warps.use", true
                ),
                true,
                System.currentTimeMillis(),
                System.currentTimeMillis()
        );
    }

    public Rank withDisplayName(String newDisplayName) {
        return new Rank(id, newDisplayName, prefix, suffix, weight, color, parents, permissions, isDefault, createdTimestamp, System.currentTimeMillis());
    }

    public Rank withPrefix(String newPrefix) {
        return new Rank(id, displayName, newPrefix, suffix, weight, color, parents, permissions, isDefault, createdTimestamp, System.currentTimeMillis());
    }

    public Rank withSuffix(String newSuffix) {
        return new Rank(id, displayName, prefix, newSuffix, weight, color, parents, permissions, isDefault, createdTimestamp, System.currentTimeMillis());
    }

    public Rank withWeight(int newWeight) {
        return new Rank(id, displayName, prefix, suffix, newWeight, color, parents, permissions, isDefault, createdTimestamp, System.currentTimeMillis());
    }

    public Rank withColor(String newColor) {
        return new Rank(id, displayName, prefix, suffix, weight, newColor, parents, permissions, isDefault, createdTimestamp, System.currentTimeMillis());
    }

    public Rank withParents(Set<String> newParents) {
        return new Rank(id, displayName, prefix, suffix, weight, color, newParents, permissions, isDefault, createdTimestamp, System.currentTimeMillis());
    }

    public Rank withPermissions(Map<String, Boolean> newPermissions) {
        return new Rank(id, displayName, prefix, suffix, weight, color, parents, newPermissions, isDefault, createdTimestamp, System.currentTimeMillis());
    }

    public Rank withDefault(boolean newDefault) {
        return new Rank(id, displayName, prefix, suffix, weight, color, parents, permissions, newDefault, createdTimestamp, System.currentTimeMillis());
    }

    public Map<String, Object> serialize() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", id);
        map.put("displayName", displayName);
        map.put("prefix", prefix);
        map.put("suffix", suffix);
        map.put("weight", weight);
        map.put("color", color);
        map.put("parents", new ArrayList<>(parents));
        map.put("permissions", new LinkedHashMap<>(permissions));
        map.put("isDefault", isDefault);
        map.put("createdTimestamp", createdTimestamp);
        map.put("lastModifiedTimestamp", lastModifiedTimestamp);
        return map;
    }

    @SuppressWarnings("unchecked")
    public static Rank deserialize(Map<String, Object> map) {
        if (map == null) return null;

        String id = (String) map.get("id");
        if (id == null) return null;

        String displayName = (String) map.getOrDefault("displayName", id);
        String prefix = (String) map.getOrDefault("prefix", "");
        String suffix = (String) map.getOrDefault("suffix", "");
        int weight = map.get("weight") instanceof Number n ? n.intValue() : 0;
        String color = (String) map.getOrDefault("color", "<white>");

        Set<String> parents = new LinkedHashSet<>();
        if (map.get("parents") instanceof List<?> list) {
            for (Object obj : list) {
                if (obj instanceof String s) parents.add(s.toLowerCase(Locale.ROOT).trim());
            }
        }

        Map<String, Boolean> perms = new LinkedHashMap<>();
        if (map.get("permissions") instanceof Map<?, ?> permMap) {
            for (Map.Entry<?, ?> entry : permMap.entrySet()) {
                if (entry.getKey() instanceof String k) {
                    boolean val = Boolean.TRUE.equals(entry.getValue());
                    perms.put(k.toLowerCase(Locale.ROOT).trim(), val);
                }
            }
        }

        boolean isDefault = Boolean.TRUE.equals(map.get("isDefault"));
        long created = map.get("createdTimestamp") instanceof Number n ? n.longValue() : System.currentTimeMillis();
        long modified = map.get("lastModifiedTimestamp") instanceof Number n ? n.longValue() : System.currentTimeMillis();

        return new Rank(id, displayName, prefix, suffix, weight, color, parents, perms, isDefault, created, modified);
    }
}
