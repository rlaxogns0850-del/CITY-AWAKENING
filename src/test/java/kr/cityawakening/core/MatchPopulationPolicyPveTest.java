package kr.cityawakening.core;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MatchPopulationPolicyPveTest {
    @Test void pveAllowsSoloAndCoopPartiesUpToFour() {
        assertTrue(MatchPopulationPolicy.allows(GameModeType.PVE, 1, 2, 16));
        assertFalse(MatchPopulationPolicy.allows(GameModeType.PVE, 0, 2, 16));
        assertTrue(MatchPopulationPolicy.allows(GameModeType.PVE, 2, 2, 16));
        assertTrue(MatchPopulationPolicy.allows(GameModeType.PVE, 3, 2, 16));
        assertTrue(MatchPopulationPolicy.allows(GameModeType.PVE, 4, 2, 16));
        assertFalse(MatchPopulationPolicy.allows(GameModeType.PVE, 5, 2, 16));
        assertEquals(1, MatchPopulationPolicy.minimumPlayers(GameModeType.PVE, 2));
        assertEquals(4, MatchPopulationPolicy.maximumPlayers(GameModeType.PVE, 2, 16));
    }

    @Test void existingPvpPopulationRulesRemainUnchanged() {
        assertEquals(2, MatchPopulationPolicy.minimumPlayers(GameModeType.SOLO, 2));
        assertEquals(16, MatchPopulationPolicy.maximumPlayers(GameModeType.TEAM, 2, 16));
        assertTrue(MatchPopulationPolicy.allows(GameModeType.SOLO, 2, 2, 16));
        assertFalse(MatchPopulationPolicy.allows(GameModeType.SOLO, 1, 2, 16));
    }
}
