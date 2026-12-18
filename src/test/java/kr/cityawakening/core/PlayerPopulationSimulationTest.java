package kr.cityawakening.core;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Deterministic player-count simulation using the same production population
 * policy and team balancer used by MatchManager and TeamManager.
 */
class PlayerPopulationSimulationTest {
    @Test
    void simulatesEveryAllowedPlayerCountFromTwoThroughSixteen() {
        for (int count = 2; count <= 16; count++) {
            final int simulatedCount = count;
            assertTrue(MatchPopulationPolicy.allows(simulatedCount, 2, 16),
                "Lobby must accept " + simulatedCount + " players");
            List<UUID> players = java.util.stream.IntStream.range(0, simulatedCount)
                .mapToObj(i -> UUID.nameUUIDFromBytes(
                    ("simulation-" + simulatedCount + "-" + i).getBytes(StandardCharsets.UTF_8)))
                .toList();

            var teams = TeamBalancer.assignBalanced(players);
            long red = teams.values().stream().filter(team -> team == MatchTeam.RED).count();
            long blue = teams.values().stream().filter(team -> team == MatchTeam.BLUE).count();

            assertEquals(count, teams.size(), "All simulated players must be assigned exactly once");
            assertEquals(count, red + blue);
            assertTrue(Math.abs(red - blue) <= 1,
                "Team imbalance must be at most one for " + count + " players");
        }
    }

    @Test
    void rejectsPopulationBelowAndAboveTheConfiguredRange() {
        assertFalse(MatchPopulationPolicy.allows(1, 2, 16));
        assertFalse(MatchPopulationPolicy.allows(17, 2, 16));
    }
}
