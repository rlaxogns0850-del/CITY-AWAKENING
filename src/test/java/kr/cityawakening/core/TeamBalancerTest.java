package kr.cityawakening.core;
import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
class TeamBalancerTest {
    @Test
    void assignsEveryUniquePlayerOnce() {
        List<UUID> ids = List.of(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
        var result = TeamBalancer.assignBalanced(ids);
        assertEquals(4, result.size());
        assertTrue(result.keySet().containsAll(ids));
    }
    @Test
    void balancesEverySupportedPlayerCount() {
        for (int count = 2; count <= 16; count++) {
            List<UUID> ids = java.util.stream.IntStream.range(0, count)
                .mapToObj(i -> UUID.nameUUIDFromBytes(("player-" + i).getBytes()))
                .toList();
            var result = TeamBalancer.assignBalanced(ids);
            long red = result.values().stream().filter(t -> t == MatchTeam.RED).count();
            long blue = result.values().stream().filter(t -> t == MatchTeam.BLUE).count();
            assertTrue(Math.abs(red - blue) <= 1, "count=" + count);
        }
    }
    @Test
    void ignoresDuplicateAndNullIds() {
        UUID id = UUID.randomUUID();
        var result = TeamBalancer.assignBalanced(Arrays.asList(id, id, null));
        assertEquals(1, result.size());
        assertTrue(result.containsKey(id));
    }
}
