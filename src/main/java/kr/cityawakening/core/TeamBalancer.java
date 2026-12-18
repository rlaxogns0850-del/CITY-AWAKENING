package kr.cityawakening.core;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
public final class TeamBalancer {
    private TeamBalancer() {}
    public static Map<UUID, MatchTeam> assignBalanced(List<UUID> playerIds) {
        Map<UUID, MatchTeam> result = new LinkedHashMap<>();
        int red = 0, blue = 0;
        for (UUID id : playerIds) {
            if (id == null || result.containsKey(id)) continue;
            MatchTeam team = red <= blue ? MatchTeam.RED : MatchTeam.BLUE;
            result.put(id, team);
            if (team == MatchTeam.RED) red++; else blue++;
        }
        return Map.copyOf(result);
    }
}
