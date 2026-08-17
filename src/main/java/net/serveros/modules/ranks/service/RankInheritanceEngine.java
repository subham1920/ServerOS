package net.serveros.modules.ranks.service;

import net.serveros.modules.ranks.model.Rank;

import java.util.*;

/**
 * Service managing DAG inheritance validation, cycle detection, and hierarchy traversal.
 */
public class RankInheritanceEngine {

    /**
     * Validates whether adding a parent to a child rank would introduce a cycle.
     *
     * @param allRanks  Map of all loaded ranks by ID
     * @param childId   The rank acquiring a parent
     * @param parentId  The prospective parent rank
     * @return true if safe (no cycle), false if cycle detected or invalid reference
     */
    public boolean canInherit(Map<String, Rank> allRanks, String childId, String parentId) {
        if (childId == null || parentId == null) return false;
        String c = childId.toLowerCase().trim();
        String p = parentId.toLowerCase().trim();

        if (c.equalsIgnoreCase(p)) return false; // Self inheritance
        if (!allRanks.containsKey(p)) return false; // Non-existent parent

        // DFS check: Does parentId already inherit childId directly or transitively?
        Set<String> visited = new HashSet<>();
        return !reaches(allRanks, p, c, visited);
    }

    private boolean reaches(Map<String, Rank> allRanks, String current, String target, Set<String> visited) {
        if (current.equalsIgnoreCase(target)) return true;
        if (!visited.add(current)) return false;

        Rank rank = allRanks.get(current);
        if (rank == null) return false;

        for (String parent : rank.parents()) {
            if (reaches(allRanks, parent, target, visited)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Resolves all ancestor ranks for a rank in breadth-first or depth-first order,
     * sorted by rank weight descending.
     */
    public List<Rank> resolveInheritedRanks(Map<String, Rank> allRanks, Rank startRank) {
        if (startRank == null) return Collections.emptyList();

        Set<String> visited = new HashSet<>();
        List<Rank> inherited = new ArrayList<>();
        Queue<String> queue = new ArrayDeque<>(startRank.parents());

        while (!queue.isEmpty()) {
            String parentId = queue.poll();
            if (visited.add(parentId)) {
                Rank parent = allRanks.get(parentId);
                if (parent != null) {
                    inherited.add(parent);
                    for (String grandParent : parent.parents()) {
                        if (!visited.contains(grandParent)) {
                            queue.add(grandParent);
                        }
                    }
                }
            }
        }

        // Sort inherited parents by weight descending
        inherited.sort((a, b) -> Integer.compare(b.weight(), a.weight()));
        return Collections.unmodifiableList(inherited);
    }
}
