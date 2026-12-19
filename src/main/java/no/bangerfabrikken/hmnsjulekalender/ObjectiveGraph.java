package no.bangerfabrikken.hmnsjulekalender;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Small deterministic objective dependency graph for a player's investigation.
 * Definitions are immutable after construction; completion is held per instance
 * so separate players can use independent graph instances.
 */
public final class ObjectiveGraph {
    public record Objective(String id, String phase, String title, Set<String> prerequisites) {
        public Objective {
            if (id == null || !id.matches("[a-z0-9_.-]{3,64}")) {
                throw new IllegalArgumentException("Invalid objective id");
            }
            if (phase == null || phase.isBlank()) throw new IllegalArgumentException("Phase is required");
            if (title == null || title.isBlank()) throw new IllegalArgumentException("Title is required");
            prerequisites = Set.copyOf(prerequisites == null ? Set.of() : prerequisites);
            if (prerequisites.contains(id)) throw new IllegalArgumentException("Objective cannot depend on itself");
        }
    }

    private final Map<String, Objective> objectives;
    private final Set<String> completed = new LinkedHashSet<>();

    public ObjectiveGraph(Collection<Objective> definitions) {
        Map<String, Objective> indexed = new LinkedHashMap<>();
        for (Objective objective : definitions) {
            if (indexed.putIfAbsent(objective.id(), objective) != null) {
                throw new IllegalArgumentException("Duplicate objective: " + objective.id());
            }
        }
        for (Objective objective : indexed.values()) {
            for (String prerequisite : objective.prerequisites()) {
                if (!indexed.containsKey(prerequisite)) {
                    throw new IllegalArgumentException("Unknown prerequisite " + prerequisite + " for " + objective.id());
                }
            }
        }
        ensureAcyclic(indexed);
        objectives = Map.copyOf(indexed);
    }

    public boolean isUnlocked(String objectiveId) {
        Objective objective = objectives.get(objectiveId);
        return objective != null && completed.containsAll(objective.prerequisites());
    }

    public boolean complete(String objectiveId) {
        if (!isUnlocked(objectiveId)) return false;
        return completed.add(objectiveId);
    }

    public boolean isCompleted(String objectiveId) { return completed.contains(objectiveId); }

    public Set<String> completedIds() { return Set.copyOf(completed); }

    public Set<String> availableIds() {
        Set<String> available = new LinkedHashSet<>();
        for (Objective objective : objectives.values()) {
            if (!completed.contains(objective.id()) && isUnlocked(objective.id())) available.add(objective.id());
        }
        return Set.copyOf(available);
    }

    public Objective objective(String id) { return objectives.get(id); }

    public boolean restoreCompleted(Collection<String> ids) {
        if (ids == null) return false;
        Set<String> candidate = new LinkedHashSet<>();
        for (String id : ids) {
            if (!objectives.containsKey(id)) return false;
            candidate.add(id);
        }
        // Every restored completion must have all prerequisites restored too.
        for (String id : candidate) {
            if (!candidate.containsAll(objectives.get(id).prerequisites())) return false;
        }
        completed.clear();
        completed.addAll(candidate);
        return true;
    }

    private static void ensureAcyclic(Map<String, Objective> indexed) {
        Set<String> visiting = new LinkedHashSet<>();
        Set<String> visited = new LinkedHashSet<>();
        for (String id : indexed.keySet()) visit(id, indexed, visiting, visited);
    }

    private static void visit(String id, Map<String, Objective> indexed,
                              Set<String> visiting, Set<String> visited) {
        if (visited.contains(id)) return;
        if (!visiting.add(id)) throw new IllegalArgumentException("Objective dependency cycle at " + id);
        for (String prerequisite : indexed.get(id).prerequisites()) {
            visit(prerequisite, indexed, visiting, visited);
        }
        visiting.remove(id);
        visited.add(id);
    }
}
