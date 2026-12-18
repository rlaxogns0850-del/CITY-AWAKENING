package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class TimedMarkerTrackerTest {
    @Test
    void overlappingMarkersRemainActiveUntilTheLastExpiry() {
        TimedMarkerTracker tracker = new TimedMarkerTracker();
        UUID target = UUID.randomUUID();
        var first = tracker.begin(target);
        var second = tracker.begin(target);

        assertEquals(first, second);
        assertEquals(1, tracker.activeTargetCount());
        assertFalse(tracker.expire(first));
        assertTrue(tracker.expire(second));
        assertEquals(0, tracker.activeTargetCount());
    }

    @Test
    void staleExpiryCannotCancelANewSessionAfterClear() {
        TimedMarkerTracker tracker = new TimedMarkerTracker();
        UUID target = UUID.randomUUID();
        var oldToken = tracker.begin(target);
        tracker.clear(target);
        var newToken = tracker.begin(target);

        assertNotEquals(oldToken, newToken);
        assertFalse(tracker.expire(oldToken));
        assertEquals(1, tracker.activeTargetCount());
        assertTrue(tracker.expire(newToken));
        assertEquals(0, tracker.activeTargetCount());
    }

    @Test
    void differentTargetsAreTrackedIndependently() {
        TimedMarkerTracker tracker = new TimedMarkerTracker();
        UUID firstTarget = UUID.randomUUID();
        UUID secondTarget = UUID.randomUUID();
        var first = tracker.begin(firstTarget);
        var second = tracker.begin(secondTarget);

        assertEquals(2, tracker.activeTargetCount());
        tracker.clear(firstTarget);
        assertFalse(tracker.expire(first));
        assertEquals(1, tracker.activeTargetCount());
        assertTrue(tracker.expire(second));
        assertEquals(0, tracker.activeTargetCount());
    }

    @Test
    void clearAllInvalidatesEveryOutstandingExpiry() {
        TimedMarkerTracker tracker = new TimedMarkerTracker();
        var first = tracker.begin(UUID.randomUUID());
        var second = tracker.begin(UUID.randomUUID());
        tracker.clearAll();

        assertFalse(tracker.expire(first));
        assertFalse(tracker.expire(second));
        assertEquals(0, tracker.activeTargetCount());
    }
}
