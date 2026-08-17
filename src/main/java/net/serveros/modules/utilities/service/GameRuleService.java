package net.serveros.modules.utilities.service;

import net.serveros.ServerOSPlugin;
import net.serveros.modules.utilities.model.TypedGameRule;
import org.bukkit.GameRule;
import org.bukkit.World;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Service managing Paper/Bukkit GameRules with strict type-safety and validation.
 */
public class GameRuleService {

    private final ServerOSPlugin plugin;
    private final Map<String, TypedGameRule<?>> rulesByName = new ConcurrentHashMap<>();
    private final List<TypedGameRule<?>> allRules = new ArrayList<>();

    public GameRuleService(ServerOSPlugin plugin) {
        this.plugin = Objects.requireNonNull(plugin, "plugin cannot be null");
        initCatalog();
    }

    private void initCatalog() {
        try {
            for (GameRule<?> rule : GameRule.values()) {
                Class<?> type = rule.getType();
                String name = rule.getName();
                String category = resolveCategory(name);
                String desc = formatDescription(name);

                if (type == Boolean.class) {
                    @SuppressWarnings("unchecked")
                    TypedGameRule<Boolean> typed = new TypedGameRule<>((GameRule<Boolean>) rule, name, Boolean.class, category, desc);
                    rulesByName.put(name.toLowerCase(), typed);
                    allRules.add(typed);
                } else if (type == Integer.class) {
                    @SuppressWarnings("unchecked")
                    TypedGameRule<Integer> typed = new TypedGameRule<>((GameRule<Integer>) rule, name, Integer.class, category, desc);
                    rulesByName.put(name.toLowerCase(), typed);
                    allRules.add(typed);
                }
            }
        } catch (Throwable ignored) {}

        allRules.sort(Comparator.comparing(TypedGameRule::name));
    }

    public void registerRule(TypedGameRule<?> rule) {
        if (rule != null) {
            rulesByName.put(rule.name().toLowerCase(), rule);
            allRules.add(rule);
            allRules.sort(Comparator.comparing(TypedGameRule::name));
        }
    }

    private String resolveCategory(String name) {
        String lower = name.toLowerCase();
        if (lower.contains("mob") || lower.contains("entity") || lower.contains("warden") || lower.contains("trader") || lower.contains("patrol")) {
            return "Mobs & Entities";
        }
        if (lower.contains("day") || lower.contains("weather") || lower.contains("fire") || lower.contains("snow") || lower.contains("tick")) {
            return "World & Environment";
        }
        if (lower.contains("inventory") || lower.contains("damage") || lower.contains("death") || lower.contains("respawn") || lower.contains("sleep")) {
            return "Player Mechanics";
        }
        return "General / Admin";
    }

    private String formatDescription(String name) {
        StringBuilder sb = new StringBuilder();
        for (char c : name.toCharArray()) {
            if (Character.isUpperCase(c) && sb.length() > 0) {
                sb.append(" ");
            }
            sb.append(c);
        }
        return sb.toString();
    }

    public List<TypedGameRule<?>> getAllRules() {
        return Collections.unmodifiableList(allRules);
    }

    public Optional<TypedGameRule<?>> getRule(String name) {
        if (name == null) return Optional.empty();
        return Optional.ofNullable(rulesByName.get(name.toLowerCase()));
    }

    public <T> T getValue(World world, TypedGameRule<T> rule) {
        Objects.requireNonNull(world, "world cannot be null");
        Objects.requireNonNull(rule, "rule cannot be null");
        if (rule.rule() == null) {
            return null;
        }
        return world.getGameRuleValue(rule.rule());
    }

    public <T> boolean setValue(World world, TypedGameRule<T> rule, T value) {
        Objects.requireNonNull(world, "world cannot be null");
        Objects.requireNonNull(rule, "rule cannot be null");
        Objects.requireNonNull(value, "value cannot be null");

        if (rule.rule() == null) {
            return true;
        }

        if (plugin.getServer().isPrimaryThread()) {
            return world.setGameRule(rule.rule(), value);
        } else {
            plugin.getServer().getScheduler().runTask(plugin, () -> world.setGameRule(rule.rule(), value));
            return true;
        }
    }

    public boolean toggleBooleanRule(World world, TypedGameRule<Boolean> rule) {
        Boolean current = getValue(world, rule);
        boolean updated = (current == null) || !current;
        setValue(world, rule, updated);
        return updated;
    }
}
