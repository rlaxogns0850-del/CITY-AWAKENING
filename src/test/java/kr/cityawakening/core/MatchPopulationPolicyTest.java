package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MatchPopulationPolicyTest {
    @Test
    void rejectsZeroAndOnePlayer() {
        assertFalse(MatchPopulationPolicy.allows(0, 2, 16));
        assertFalse(MatchPopulationPolicy.allows(1, 2, 16));
    }

    @Test
    void acceptsTheMinimumOfTwoPlayers() {
        assertTrue(MatchPopulationPolicy.allows(2, 2, 16));
    }

    @Test
    void acceptsEveryPopulationThroughSixteen() {
        for (int players = 2; players <= 16; players++)
            assertTrue(MatchPopulationPolicy.allows(players, 2, 16), "players=" + players);
    }

    @Test
    void rejectsSeventeenOrMorePlayers() {
        assertFalse(MatchPopulationPolicy.allows(17, 2, 16));
        assertFalse(MatchPopulationPolicy.allows(32, 2, 16));
    }

    @Test
    void clampsInvalidConfigurationToAtLeastTwoAndConsistentBounds() {
        assertEquals(2, MatchPopulationPolicy.minimumPlayers(0));
        assertEquals(2, MatchPopulationPolicy.minimumPlayers(-5));
        assertEquals(8, MatchPopulationPolicy.minimumPlayers(8));
        assertEquals(8, MatchPopulationPolicy.maximumPlayers(8, 4));
        assertTrue(MatchPopulationPolicy.allows(8, 8, 4));
        assertFalse(MatchPopulationPolicy.allows(7, 8, 4));
    }
}
