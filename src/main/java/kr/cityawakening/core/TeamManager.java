package kr.cityawakening.core;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
public final class TeamManager {
    private final Scoreboard scoreboard;
    private final Team redTeam;
    private final Team blueTeam;
    private final Map<UUID, MatchTeam> memberships = new HashMap<>();
    private final Map<UUID, String> entries = new HashMap<>();
    public TeamManager() {
        this.scoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
        this.redTeam = createTeam("caw_red", ChatColor.RED, "RED");
        this.blueTeam = createTeam("caw_blue", ChatColor.AQUA, "BLUE");
    }
    private Team createTeam(String baseName, ChatColor color, String displayName) {
        String name = baseName;
        int suffix = 1;
        while (scoreboard.getTeam(name) != null) name = baseName + suffix++;
        Team team = scoreboard.registerNewTeam(name);
        team.setDisplayName(displayName);
        team.setColor(color);
        team.setAllowFriendlyFire(false);
        return team;
    }
    public void assignBalanced(List<Player> players) {
        clearAssignments();
        List<UUID> ids = new ArrayList<>();
        for (Player player : players) ids.add(player.getUniqueId());
        Map<UUID, MatchTeam> assignment = TeamBalancer.assignBalanced(ids);
        for (Player player : players) {
            MatchTeam team = assignment.get(player.getUniqueId());
            if (team == null) continue;
            (team == MatchTeam.RED ? redTeam : blueTeam).addEntry(player.getName());
            memberships.put(player.getUniqueId(), team);
            entries.put(player.getUniqueId(), player.getName());
            player.sendMessage((team == MatchTeam.RED ? ChatColor.RED : ChatColor.AQUA)
                + "팀 배정: " + (team == MatchTeam.RED ? "RED 팀" : "BLUE 팀"));
        }
    }
    public boolean isSameTeam(UUID first, UUID second) {
        MatchTeam firstTeam = memberships.get(first);
        return firstTeam != null && firstTeam == memberships.get(second);
    }
    public MatchTeam getTeam(UUID playerId) { return memberships.get(playerId); }
    public void remove(Player player) {
        UUID id = player.getUniqueId();
        MatchTeam team = memberships.remove(id);
        String entry = entries.remove(id);
        if (team != null && entry != null)
            (team == MatchTeam.RED ? redTeam : blueTeam).removeEntry(entry);
    }
    public void clearAssignments() {
        for (Map.Entry<UUID, MatchTeam> membership : memberships.entrySet()) {
            String entry = entries.get(membership.getKey());
            if (entry != null)
                (membership.getValue() == MatchTeam.RED ? redTeam : blueTeam).removeEntry(entry);
        }
        memberships.clear();
        entries.clear();
    }
    public void shutdown() {
        clearAssignments();
        redTeam.unregister();
        blueTeam.unregister();
    }
}
