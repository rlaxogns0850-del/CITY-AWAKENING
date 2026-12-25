package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import static org.junit.jupiter.api.Assertions.*;

class RevealEffectWiringTest {
    @Test
    void abilityManagerDelegatesAllRevealEffectsToTheSharedEngine() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/AbilityManager.java"));
        assertTrue(source.contains("uniqueAbilityEngine.reveal(scanner, radius, durationTicks,"));
        assertTrue(source.contains("plugin.getProgressionManager().effectMultiplier(scanner.getUniqueId())"));
        assertFalse(source.contains("revealCounts"));
        assertFalse(source.contains("originalGlow"));
    }

    @Test
    void uniqueEngineUsesSessionTokensForEveryTimedMarker() throws IOException {
        String source = Files.readString(Path.of("src/main/java/kr/cityawakening/core/UniqueAbilityEngine.java"));
        assertTrue(source.contains("TimedMarkerTracker markerTracker"));
        assertTrue(source.contains("TimedMarkerTracker.Token token = markerTracker.begin(id)"));
        assertTrue(source.contains("markerTracker.expire(token)"));
        assertTrue(source.contains("markerTracker.clear(id)"));
        assertTrue(source.contains("markerTracker.clearAll()"));
    }
}
