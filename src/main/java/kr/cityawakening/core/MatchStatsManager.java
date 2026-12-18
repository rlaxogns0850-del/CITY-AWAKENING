package kr.cityawakening.core;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class MatchStatsManager {
    private static final long ASSIST_WINDOW_MILLIS = 35_000L;
    private final JavaPlugin plugin;
    private final File file;
    private final YamlConfiguration data;
    private final CombatLedger combatLedger = new CombatLedger();
    private final Map<UUID, Double> pendingDamage = new HashMap<>();

    public MatchStatsManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "stats.yml");
        this.data = YamlConfiguration.loadConfiguration(file);
    }

    public void recordMatchStarted(Collection<UUID> players) {
        combatLedger.clear();
        pendingDamage.clear();
        for (UUID id : players) {
            String path = path(id);
            data.set(path + ".matches", data.getInt(path + ".matches") + 1);
            data.set(path + ".name", nameOf(id));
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

    public void recordDamage(UUID attacker, UUID victim, double damage, long nowMillis) {
        if (attacker == null || victim == null || attacker.equals(victim)
            || !Double.isFinite(damage) || damage <= 0.0) return;
        combatLedger.record(victim, attacker, damage, nowMillis);
        pendingDamage.merge(attacker, damage, Double::sum);
    }

    public UUID recordElimination(UUID reportedKiller, UUID victim) {
        CombatLedger.Resolution resolution = combatLedger.resolve(
            victim, reportedKiller, System.currentTimeMillis(), ASSIST_WINDOW_MILLIS, 4.0);
        String victimPath = path(victim);
        data.set(victimPath + ".deaths", data.getInt(victimPath + ".deaths") + 1);
        data.set(victimPath + ".name", nameOf(victim));

        UUID killer = resolution.killer();
        if (killer != null && !killer.equals(victim)) {
            String killerPath = path(killer);
            data.set(killerPath + ".kills", data.getInt(killerPath + ".kills") + 1);
            data.set(killerPath + ".name", nameOf(killer));
        }
        for (UUID assistant : resolution.assists()) {
            if (assistant.equals(victim) || assistant.equals(killer)) continue;
            String assistPath = path(assistant);
            data.set(assistPath + ".assists", data.getInt(assistPath + ".assists") + 1);
            data.set(assistPath + ".name", nameOf(assistant));
        }
        save();
        return killer;
    }

    public void clearCombatHistory(UUID victim) {
        combatLedger.clearVictim(victim);
    }

    public void recordRevive(UUID reviver) {
        if (reviver == null) return;
        String path = path(reviver);
        data.set(path + ".revives", data.getInt(path + ".revives") + 1);
        data.set(path + ".name", nameOf(reviver));
        save();
    }

    /** Flushes aggregated damage once per match rather than writing the YAML file per hit. */
    public void finishSession() {
        for (Map.Entry<UUID, Double> entry : pendingDamage.entrySet()) {
            String path = path(entry.getKey());
            data.set(path + ".damage", data.getDouble(path + ".damage") + entry.getValue());
            data.set(path + ".name", nameOf(entry.getKey()));
        }
        pendingDamage.clear();
        combatLedger.clear();
        save();
    }

    public PlayerStats get(UUID id) {
        String path = path(id);
        return new PlayerStats(id, data.getString(path + ".name", nameOf(id)),
            data.getInt(path + ".matches"), data.getInt(path + ".wins"), data.getInt(path + ".kills"),
            data.getInt(path + ".assists"), data.getInt(path + ".deaths"), data.getInt(path + ".revives"),
            data.getDouble(path + ".damage"));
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
            .thenComparing(Comparator.comparingInt(PlayerStats::assists).reversed())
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

    public record PlayerStats(UUID id, String name, int matches, int wins, int kills,
                              int assists, int deaths, int revives, double damage) {}
}
