package no.bangerfabrikken.hmnsjulekalender;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PuzzleStateMachineTest {
    @Test
    void puzzleRequiresUnlockStartAndCompletionInOrder() {
        var puzzle = new PuzzleStateMachine("puzzle.office_safe");
        assertEquals(PuzzleStateMachine.State.LOCKED, puzzle.state());
        assertFalse(puzzle.apply(PuzzleStateMachine.Action.START));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.UNLOCK));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.START));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.COMPLETE));
        assertEquals(PuzzleStateMachine.State.COMPLETED, puzzle.state());
        assertFalse(puzzle.apply(PuzzleStateMachine.Action.FAIL));
    }

    @Test
    void failedAttemptReturnsToAvailableAndCountsAttempt() {
        var puzzle = new PuzzleStateMachine("puzzle.generator_sequence");
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.UNLOCK));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.START));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.FAIL));
        assertEquals(PuzzleStateMachine.State.AVAILABLE, puzzle.state());
        assertEquals(1, puzzle.attempts());
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.START));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.COMPLETE));
        assertEquals(1, puzzle.attempts());
    }

    @Test
    void resetIsRecoverableAndClearsAttemptCount() {
        var puzzle = new PuzzleStateMachine("puzzle.security_keypad");
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.UNLOCK));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.START));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.FAIL));
        assertTrue(puzzle.apply(PuzzleStateMachine.Action.RESET));
        assertEquals(PuzzleStateMachine.State.AVAILABLE, puzzle.state());
        assertEquals(0, puzzle.attempts());
    }

    @Test
    void invalidIdentifiersAndSnapshotsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new PuzzleStateMachine("Office Safe"));
        var puzzle = new PuzzleStateMachine("puzzle.office_safe");
        assertFalse(puzzle.restore(null, 0));
        assertFalse(puzzle.restore(PuzzleStateMachine.State.LOCKED, 1));
        assertFalse(puzzle.restore(PuzzleStateMachine.State.AVAILABLE, -1));
        assertTrue(puzzle.restore(PuzzleStateMachine.State.IN_PROGRESS, 2));
        assertEquals(2, puzzle.attempts());
    }
}
