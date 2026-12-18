package kr.cityawakening.core;

import org.bukkit.GameMode;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

class PlayerSnapshotStoreTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void snapshotSurvivesStoreRecreationAndCanBeConsumedAfterRestore() throws Exception {
        Logger logger = Logger.getLogger("snapshot-store-test");
        UUID playerId = UUID.randomUUID();
        PlayerSnapshotStore firstStore = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);

        // Arrays intentionally contain no Bukkit ItemStack instances: this unit test
        // verifies durable metadata without requiring a running Bukkit ItemFactory.
        ItemStack[] storage = new ItemStack[36];
        ItemStack[] armor = new ItemStack[4];
        MatchPlayerSnapshot original = new MatchPlayerSnapshot(
            storage, armor, null, null,
            4, true, false,
            GameMode.SURVIVAL, 16.5, 13, 5.25f,
            9, 0.75f, 111, 40, List.of()
        );

        firstStore.saveAll(Map.of(playerId, original));
        Path snapshotFile = temporaryDirectory.resolve("player-snapshots.yml");
        assertTrue(Files.exists(snapshotFile));
        assertFalse(Files.exists(temporaryDirectory.resolve("player-snapshots.yml.tmp")));

        // Simulate process restart by constructing a new store from the same data folder.
        PlayerSnapshotStore afterRestart = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);
        Map<UUID, MatchPlayerSnapshot> recovered = afterRestart.loadAll();
        assertEquals(1, recovered.size());
        assertTrue(recovered.containsKey(playerId));

        var verified = new org.bukkit.configuration.file.YamlConfiguration();
        recovered.get(playerId).saveTo(verified.createSection("snapshot"));
        var section = verified.getConfigurationSection("snapshot");
        assertNotNull(section);

        assertEquals("SURVIVAL", section.getString("game-mode"));
        assertEquals(16.5, section.getDouble("health"), 0.0001);
        assertEquals(13, section.getInt("food"));
        assertEquals(5.25f, (float) section.getDouble("saturation"), 0.0001f);
        assertEquals(9, section.getInt("level"));
        assertEquals(0.75f, (float) section.getDouble("exp"), 0.0001f);
        assertEquals(111, section.getInt("total-exp"));
        assertEquals(40, section.getInt("fire-ticks"));
        assertEquals(36, section.getInt("storage-size"));
        assertEquals(4, section.getInt("armor-size"));
        assertTrue(section.getConfigurationSection("storage").getKeys(false).isEmpty());
        assertTrue(section.getConfigurationSection("armor").getKeys(false).isEmpty());
        assertNull(section.getItemStack("offhand"));
        assertNull(section.getItemStack("cursor"));
        assertEquals(4, section.getInt("held-slot"));
        assertTrue(section.getBoolean("allow-flight"));
        assertFalse(section.getBoolean("flying"));

        afterRestart.remove(playerId);
        PlayerSnapshotStore afterConsume = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);
        assertTrue(afterConsume.loadAll().isEmpty());
    }

    @Test
    void savingAnEmptyBatchDoesNotCreateOrMutateTheSnapshotFile() throws Exception {
        Logger logger = Logger.getLogger("snapshot-store-empty-test");
        PlayerSnapshotStore store = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);
        store.saveAll(Map.of());
        assertFalse(Files.exists(temporaryDirectory.resolve("player-snapshots.yml")));
        assertTrue(store.loadAll().isEmpty());
    }
}
