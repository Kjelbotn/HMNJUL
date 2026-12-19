package no.bangerfabrikken.hmnsjulekalender;

import java.util.Objects;

/**
 * Pure, server-authoritative lifecycle for one puzzle in a single-player run.
 * This class deliberately has no Minecraft dependencies so transitions can be
 * exhaustively unit-tested without booting a game server.
 */
public final class PuzzleStateMachine {
    public enum State {
        LOCKED,
        AVAILABLE,
        IN_PROGRESS,
        COMPLETED
    }

    public enum Action {
        UNLOCK,
        START,
        FAIL,
        RESET,
        COMPLETE
    }

    private final String id;
    private State state;
    private int attempts;

    public PuzzleStateMachine(String id) {
        if (id == null || !id.matches("[a-z0-9_.-]{3,64}")) {
            throw new IllegalArgumentException("Puzzle id must be a stable lowercase identifier");
        }
        this.id = id;
        this.state = State.LOCKED;
    }

    public String id() { return id; }
    public State state() { return state; }
    public int attempts() { return attempts; }
    public boolean isCompleted() { return state == State.COMPLETED; }

    /**
     * Applies a legal transition. Illegal transitions return false and leave
     * the state untouched, making duplicate packets/clicks harmless.
     */
    public boolean apply(Action action) {
        Objects.requireNonNull(action, "action");
        return switch (action) {
            case UNLOCK -> transition(State.LOCKED, State.AVAILABLE);
            case START -> transition(State.AVAILABLE, State.IN_PROGRESS);
            case FAIL -> failAttempt();
            case RESET -> reset();
            case COMPLETE -> transition(State.IN_PROGRESS, State.COMPLETED);
        };
    }

    private boolean transition(State expected, State next) {
        if (state != expected) return false;
        state = next;
        return true;
    }

    private boolean failAttempt() {
        if (state != State.IN_PROGRESS) return false;
        attempts++;
        state = State.AVAILABLE;
        return true;
    }

    private boolean reset() {
        if (state == State.LOCKED) return false;
        state = State.AVAILABLE;
        attempts = 0;
        return true;
    }

    /** Restores a validated persisted snapshot; malformed values are rejected. */
    public boolean restore(State restoredState, int restoredAttempts) {
        if (restoredState == null || restoredAttempts < 0 || restoredAttempts > 100_000) return false;
        if (restoredState == State.LOCKED && restoredAttempts != 0) return false;
        state = restoredState;
        attempts = restoredAttempts;
        return true;
    }
}
