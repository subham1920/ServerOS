package net.serveros.modules.ranks.service;

import net.serveros.modules.ranks.model.EffectivePermission;
import net.serveros.modules.ranks.model.PermissionOrigin;
import net.serveros.modules.ranks.model.Rank;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.*;

/**
 * 9-step deterministic permission evaluation engine for Internal mode.
 */
public class InternalPermissionEngine {

    private final RankInheritanceEngine inheritanceEngine;

    public InternalPermissionEngine(RankInheritanceEngine inheritanceEngine) {
        this.inheritanceEngine = Objects.requireNonNull(inheritanceEngine, "inheritanceEngine cannot be null");
    }

    /**
     * Evaluates permission for a command sender using the deterministic 9-step algorithm.
     */
    public boolean checkPermission(
            CommandSender sender,
            String permission,
            Map<String, Boolean> userOverrides,
            Rank primaryRank,
            Rank defaultRank,
            Map<String, Rank> allRanks
    ) {
        if (sender == null || permission == null || permission.isBlank()) {
            return false;
        }

        String node = permission.toLowerCase().trim();

        // 1 & 2. Direct User Overrides
        if (userOverrides != null) {
            if (userOverrides.containsKey(node)) {
                return userOverrides.get(node);
            }
        }

        // 3 & 4. Primary Rank Permissions
        if (primaryRank != null) {
            if (primaryRank.permissions().containsKey(node)) {
                return primaryRank.permissions().get(node);
            }
        }

        // 5 & 6. Inherited Parent Ranks
        if (primaryRank != null && allRanks != null) {
            List<Rank> inherited = inheritanceEngine.resolveInheritedRanks(allRanks, primaryRank);
            for (Rank parent : inherited) {
                if (parent.permissions().containsKey(node)) {
                    return parent.permissions().get(node);
                }
            }
        }

        // 7. Wildcard Node Matching
        Boolean wildcardResult = checkWildcards(node, userOverrides, primaryRank, defaultRank, allRanks);
        if (wildcardResult != null) {
            return wildcardResult;
        }

        // 8. Default Rank Permissions
        if (defaultRank != null && (primaryRank == null || !primaryRank.id().equalsIgnoreCase(defaultRank.id()))) {
            if (defaultRank.permissions().containsKey(node)) {
                return defaultRank.permissions().get(node);
            }
        }

        // 9. Server default / isOp()
        if (sender.isOp()) {
            return true;
        }

        return sender.hasPermission(permission);
    }

    private Boolean checkWildcards(
            String node,
            Map<String, Boolean> userOverrides,
            Rank primaryRank,
            Rank defaultRank,
            Map<String, Rank> allRanks
    ) {
        // Collect all wildcard parts: e.g. "serveros.homes.use" -> "serveros.homes.*", "serveros.*", "*"
        List<String> wildcardPatterns = generateWildcardPatterns(node);

        for (String pattern : wildcardPatterns) {
            if (userOverrides != null && userOverrides.containsKey(pattern)) {
                return userOverrides.get(pattern);
            }
            if (primaryRank != null && primaryRank.permissions().containsKey(pattern)) {
                return primaryRank.permissions().get(pattern);
            }
            if (primaryRank != null && allRanks != null) {
                List<Rank> inherited = inheritanceEngine.resolveInheritedRanks(allRanks, primaryRank);
                for (Rank parent : inherited) {
                    if (parent.permissions().containsKey(pattern)) {
                        return parent.permissions().get(pattern);
                    }
                }
            }
            if (defaultRank != null && defaultRank.permissions().containsKey(pattern)) {
                return defaultRank.permissions().get(pattern);
            }
        }

        return null;
    }

    public List<String> generateWildcardPatterns(String node) {
        List<String> patterns = new ArrayList<>();
        int lastDot = node.lastIndexOf('.');
        String current = node;

        while (lastDot != -1) {
            current = current.substring(0, lastDot);
            patterns.add(current + ".*");
            lastDot = current.lastIndexOf('.');
        }
        patterns.add("*");
        return patterns;
    }

    /**
     * Resolves a detailed list of all effective permissions and their exact origins for inspection.
     */
    public List<EffectivePermission> resolveEffectivePermissions(
            Map<String, Boolean> userOverrides,
            Rank primaryRank,
            Rank defaultRank,
            Map<String, Rank> allRanks
    ) {
        Map<String, EffectivePermission> resolved = new LinkedHashMap<>();

        // 1. Default Rank
        if (defaultRank != null) {
            for (Map.Entry<String, Boolean> e : defaultRank.permissions().entrySet()) {
                resolved.put(e.getKey(), new EffectivePermission(e.getKey(), e.getValue(), PermissionOrigin.DEFAULT_RANK, defaultRank.displayName()));
            }
        }

        // 2. Inherited Ranks (lowest weight to highest weight so higher overwrites)
        if (primaryRank != null && allRanks != null) {
            List<Rank> inherited = new ArrayList<>(inheritanceEngine.resolveInheritedRanks(allRanks, primaryRank));
            Collections.reverse(inherited); // Lowest weight first
            for (Rank parent : inherited) {
                for (Map.Entry<String, Boolean> e : parent.permissions().entrySet()) {
                    resolved.put(e.getKey(), new EffectivePermission(e.getKey(), e.getValue(), PermissionOrigin.INHERITED_RANK, parent.displayName()));
                }
            }
        }

        // 3. Primary Rank
        if (primaryRank != null) {
            for (Map.Entry<String, Boolean> e : primaryRank.permissions().entrySet()) {
                resolved.put(e.getKey(), new EffectivePermission(e.getKey(), e.getValue(), PermissionOrigin.PRIMARY_RANK, primaryRank.displayName()));
            }
        }

        // 4. Direct User Overrides
        if (userOverrides != null) {
            for (Map.Entry<String, Boolean> e : userOverrides.entrySet()) {
                resolved.put(e.getKey(), new EffectivePermission(e.getKey(), e.getValue(), PermissionOrigin.DIRECT_USER, "User Override"));
            }
        }

        return new ArrayList<>(resolved.values());
    }
}
