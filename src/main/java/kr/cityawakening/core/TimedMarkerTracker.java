package kr.cityawakening.core;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Reference-counts overlapping temporary markers and invalidates stale expiry
 * callbacks when a player is cleared or a new marker session begins.
 */
final class TimedMarkerTracker {
    private final Map<UUID, State> active = new HashMap<>();
    private long nextGeneration;

    Token begin(UUID targetId) {
        Objects.requireNonNull(targetId, "targetId");
        State current = active.get(targetId);
        if (current != null) {
            current.remaining++;
            return current.token;
        }
        Token token = new Token(targetId, ++nextGeneration);
        active.put(targetId, new State(token));
        return token;
    }

    /** Returns true only when the last expiry in the current session completes. */
    boolean expire(Token token) {
        if (token == null) return false;
        State state = active.get(token.targetId());
        if (state == null || !state.token.equals(token)) return false;
        state.remaining--;
        if (state.remaining > 0) return false;
        active.remove(token.targetId());
        return true;
    }

    void clear(UUID targetId) { active.remove(targetId); }

    void clearAll() { active.clear(); }

    int activeTargetCount() { return active.size(); }

    private static final class State {
        private final Token token;
        private int remaining = 1;
        private State(Token token) { this.token = token; }
    }

    record Token(UUID targetId, long generation) {}
}
