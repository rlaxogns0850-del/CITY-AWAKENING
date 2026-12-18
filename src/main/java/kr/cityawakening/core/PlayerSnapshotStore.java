package kr.cityawakening.core;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Durable pre-match snapshots used to recover player state after a crash/restart. */
final class PlayerSnapshotStore {
    private final Path file;
    private final Logger logger;
    private YamlConfiguration data;

    PlayerSnapshotStore(File pluginDataFolder, Logger logger) {
        this.file = pluginDataFolder.toPath().resolve("player-snapshots.yml");
        this.logger = logger;
        this.data = YamlConfiguration.loadConfiguration(file.toFile());
    }

    Map<UUID, MatchPlayerSnapshot> loadAll() {
        Map<UUID, MatchPlayerSnapshot> snapshots = new HashMap<>();
        ConfigurationSection root = data.getConfigurationSection("snapshots");
        if (root == null) return snapshots;

        for (String key : root.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                ConfigurationSection section = root.getConfigurationSection(key);
                if (section == null) continue;
                snapshots.put(id, MatchPlayerSnapshot.loadFrom(section));
            } catch (RuntimeException ex) {
                logger.log(Level.SEVERE, "Could not recover player snapshot " + key, ex);
            }
        }
        return snapshots;
    }

    MatchPlayerSnapshot load(UUID id) {
        ConfigurationSection section = data.getConfigurationSection("snapshots." + id);
        if (section == null) return null;
        try {
            return MatchPlayerSnapshot.loadFrom(section);
        } catch (RuntimeException ex) {
            logger.log(Level.SEVERE, "Could not load player snapshot " + id, ex);
            return null;
        }
    }

    void saveAll(Map<UUID, MatchPlayerSnapshot> snapshots) throws IOException {
        if (snapshots.isEmpty()) return;
        YamlConfiguration candidate = copyData();
        ConfigurationSection root = candidate.getConfigurationSection("snapshots");
        if (root == null) root = candidate.createSection("snapshots");
        for (Map.Entry<UUID, MatchPlayerSnapshot> entry : snapshots.entrySet()) {
            root.set(entry.getKey().toString(), null);
            entry.getValue().saveTo(root.createSection(entry.getKey().toString()));
        }
        persistAtomically(candidate);
    }

    void remove(UUID id) throws IOException {
        String path = "snapshots." + id;
        if (!data.contains(path)) return;
        YamlConfiguration candidate = copyData();
        candidate.set(path, null);
        persistAtomically(candidate);
    }

    private YamlConfiguration copyData() throws IOException {
        YamlConfiguration copy = new YamlConfiguration();
        try {
            copy.loadFromString(data.saveToString());
        } catch (InvalidConfigurationException ex) {
            throw new IOException("Could not clone player snapshot data", ex);
        }
        return copy;
    }

    private void persistAtomically(YamlConfiguration candidate) throws IOException {
        Path parent = file.getParent();
        if (parent != null) Files.createDirectories(parent);
        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.writeString(temporary, candidate.saveToString(), StandardCharsets.UTF_8);
            try {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
            data = candidate;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
