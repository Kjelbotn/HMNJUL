package no.bangerfabrikken.hmnsjulekalender;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ObjectiveGraphTest {
    private ObjectiveGraph graph() {
        return new ObjectiveGraph(List.of(
            new ObjectiveGraph.Objective("phase1.inspect", "crime_scene", "Inspect office", Set.of()),
            new ObjectiveGraph.Objective("phase1.safe", "crime_scene", "Open safe", Set.of("phase1.inspect")),
            new ObjectiveGraph.Objective("phase2.power", "reactor", "Restore power", Set.of("phase1.safe"))
        ));
    }

    @Test
    void objectivesUnlockOnlyAfterPrerequisites() {
        var graph = graph();
        assertEquals(Set.of("phase1.inspect"), graph.availableIds());
        assertFalse(graph.complete("phase1.safe"));
        assertTrue(graph.complete("phase1.inspect"));
        assertEquals(Set.of("phase1.safe"), graph.availableIds());
        assertTrue(graph.complete("phase1.safe"));
        assertEquals(Set.of("phase2.power"), graph.availableIds());
    }

    @Test
    void completionIsIdempotentAndUnknownIdsAreRejected() {
        var graph = graph();
        assertFalse(graph.complete("missing.objective"));
        assertTrue(graph.complete("phase1.inspect"));
        assertFalse(graph.complete("phase1.inspect"));
    }

    @Test
    void invalidDependencyGraphsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ObjectiveGraph(List.of(
            new ObjectiveGraph.Objective("phase1.a", "one", "A", Set.of("phase1.missing")))));
        assertThrows(IllegalArgumentException.class, () -> new ObjectiveGraph(List.of(
            new ObjectiveGraph.Objective("phase1.a", "one", "A", Set.of("phase1.b")),
            new ObjectiveGraph.Objective("phase1.b", "one", "B", Set.of("phase1.a")))));
    }

    @Test
    void persistedProgressMustIncludePrerequisites() {
        var graph = graph();
        assertFalse(graph.restoreCompleted(Set.of("phase1.safe")));
        assertTrue(graph.restoreCompleted(Set.of("phase1.inspect", "phase1.safe")));
        assertEquals(Set.of("phase1.power"), graph.availableIds().stream().map(id -> id.replace("phase2", "phase1")).collect(java.util.stream.Collectors.toSet()));
    }
}
