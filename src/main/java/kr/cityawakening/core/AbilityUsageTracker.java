package kr.cityawakening.core;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Low-frequency persisted telemetry for actual ability playtests.
 * Counts selections, successful active casts, and successful ultimate casts.
 */
public final class AbilityUsageTracker {
    public record AbilityUsage(String id, String name, long selections,
                               long activeUses, long ultimateUses) {
        public long totalUses() { return activeUses + ultimateUses; }
    }

    private static final class Delta {
        long selections;
        long activeUses;
        long ultimateUses;
    }

    private final JavaPlugin plugin;
    private final File file;
    private final Map<String, Delta> pending = new HashMap<>();
    private final Map<String, String> pendingNames = new HashMap<>();
    private YamlConfiguration persisted;

    public AbilityUsageTracker(JavaPlugin plugin) {
        this(plugin, plugin.getDataFolder());
    }

    AbilityUsageTracker(JavaPlugin plugin, File dataFolder) {
        this.plugin = plugin;
        this.file = new File(dataFolder, "ability-usage.yml");
        this.persisted = YamlConfiguration.loadConfiguration(file);
    }

    public synchronized void recordSelection(String id, String name) {
        increment(id, name, 0);
    }

    public synchronized void recordActiveUse(String id, String name) {
        increment(id, name, 1);
    }

    public synchronized void recordUltimateUse(String id, String name) {
        increment(id, name, 2);
    }

    private void increment(String id, String name, int type) {
        if (id == null || id.isBlank() || name == null || name.isBlank()) return;
        Delta delta = pending.computeIfAbsent(id, ignored -> new Delta());
        pendingNames.put(id, name);
        if (type == 0) delta.selections++;
        else if (type == 1) delta.activeUses++;
        else delta.ultimateUses++;
    }

    public synchronized List<AbilityUsage> top(int limit) {
        Set<String> ids = new HashSet<>();
        ConfigurationSection section = persisted.getConfigurationSection("abilities");
        if (section != null) ids.addAll(section.getKeys(false));
        ids.addAll(pending.keySet());

        List<AbilityUsage> result = new ArrayList<>();
        for (String id : ids) {
            String path = "abilities." + id;
            Delta delta = pending.getOrDefault(id, new Delta());
            String name = pendingNames.getOrDefault(id, persisted.getString(path + ".name", id));
            result.add(new AbilityUsage(
                id, name,
                persisted.getLong(path + ".selections") + delta.selections,
                persisted.getLong(path + ".active-uses") + delta.activeUses,
                persisted.getLong(path + ".ultimate-uses") + delta.ultimateUses));
        }
        result.sort(Comparator.comparingLong(AbilityUsage::totalUses).reversed()
            .thenComparing(Comparator.comparingLong(AbilityUsage::selections).reversed())
            .thenComparing(AbilityUsage::name));
        int safeLimit = Math.max(0, Math.min(limit, result.size()));
        return List.copyOf(result.subList(0, safeLimit));
    }

    /** Save buffered data at most once per minute and on plugin shutdown. */
    public synchronized void flush() {
        if (pending.isEmpty()) return;
        YamlConfiguration staged = YamlConfiguration.loadConfiguration(file);
        for (Map.Entry<String, Delta> entry : pending.entrySet()) {
            String path = "abilities." + entry.getKey();
            Delta delta = entry.getValue();
            staged.set(path + ".name", pendingNames.getOrDefault(entry.getKey(), entry.getKey()));
            staged.set(path + ".selections", staged.getLong(path + ".selections") + delta.selections);
            staged.set(path + ".active-uses", staged.getLong(path + ".active-uses") + delta.activeUses);
            staged.set(path + ".ultimate-uses", staged.getLong(path + ".ultimate-uses") + delta.ultimateUses);
        }
        try {
            if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs())
                throw new IOException("Could not create plugin data directory");
            staged.save(file);
            persisted = staged;
            pending.clear();
            pendingNames.clear();
        } catch (IOException ex) {
            plugin.getLogger().severe("Could not save ability usage telemetry: " + ex.getMessage());
        }
    }
}
