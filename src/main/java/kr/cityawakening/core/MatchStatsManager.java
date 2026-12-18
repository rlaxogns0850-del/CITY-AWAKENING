package kr.cityawakening.core;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class MatchStatsManager {
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;

    public MatchStatsManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "stats.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public void recordMatchStarted(Collection<UUID> players) {
        for (UUID id : players) {
            String path = path(id);
            data.set(path + ".matches", data.getInt(path + ".matches") + 1);
            data.set(path + ".name", nameOf(id));
        }
        save();
    }

    public void recordElimination(UUID killer, UUID victim) {
        if (killer != null && !killer.equals(victim)) {
            String path = path(killer);
            data.set(path + ".kills", data.getInt(path + ".kills") + 1);
            data.set(path + ".name", nameOf(killer));
        }
        save();
    }

    public void recordWins(Collection<UUID> winners) {
        for (UUID id : winners) {
            String path = path(id);
            data.set(path + ".wins", data.getInt(path + ".wins") + 1);
            data.set(path + ".name", nameOf(id));
        }
        save();
    }

    public PlayerStats get(UUID id) {
        String path = path(id);
        return new PlayerStats(id, data.getString(path + ".name", nameOf(id)),
            data.getInt(path + ".matches"), data.getInt(path + ".wins"), data.getInt(path + ".kills"));
    }

    public List<PlayerStats> top(int limit) {
        List<PlayerStats> result = new ArrayList<>();
        ConfigurationSection players = data.getConfigurationSection("players");
        if (players == null) return result;
        for (String key : players.getKeys(false)) {
            try {
                result.add(get(UUID.fromString(key)));
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Ignoring invalid player UUID in stats.yml: " + key);
            }
        }
        result.sort(Comparator.comparingInt(PlayerStats::wins).reversed()
            .thenComparing(Comparator.comparingInt(PlayerStats::kills).reversed())
            .thenComparing(Comparator.comparingInt(PlayerStats::matches).reversed()));
        return result.subList(0, Math.min(Math.max(0, limit), result.size()));
    }

    private String path(UUID id) { return "players." + id; }

    private String nameOf(UUID id) {
        String known = data.getString(path(id) + ".name");
        if (known != null && !known.isBlank()) return known;
        String offlineName = plugin.getServer().getOfflinePlayer(id).getName();
        return offlineName == null ? id.toString().substring(0, 8) : offlineName;
    }

    private void save() {
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs())
                throw new IOException("Could not create plugin data directory");
            data.save(file);
        } catch (IOException ex) {
            plugin.getLogger().severe("Could not save player statistics: " + ex.getMessage());
        }
    }

    public record PlayerStats(UUID id, String name, int matches, int wins, int kills) {}
}
