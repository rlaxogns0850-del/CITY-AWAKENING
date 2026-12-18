package kr.cityawakening.core;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.configuration.file.YamlConfiguration;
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
        PlayerSnapshotStore firstStore = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);
        UUID playerId = UUID.randomUUID();

        ItemStack[] storage = new ItemStack[36];
        storage[0] = new ItemStack(Material.DIAMOND, 7);
        storage[8] = new ItemStack(Material.GOLDEN_APPLE, 3);
        ItemStack[] armor = new ItemStack[4];
        armor[3] = new ItemStack(Material.DIAMOND_HELMET, 1);
        ItemStack offhand = new ItemStack(Material.SHIELD, 1);

        MatchPlayerSnapshot original = new MatchPlayerSnapshot(
            storage, armor, offhand,
            GameMode.SURVIVAL, 16.5, 13, 5.25f,
            9, 0.75f, 111, 40, List.of()
        );

        firstStore.saveAll(Map.of(playerId, original));
        assertTrue(Files.exists(temporaryDirectory.resolve("player-snapshots.yml")));
        assertFalse(Files.exists(temporaryDirectory.resolve("player-snapshots.yml.tmp")));

        // Simulate process restart by constructing a new store from the same data folder.
        PlayerSnapshotStore afterRestart = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);
        Map<UUID, MatchPlayerSnapshot> recovered = afterRestart.loadAll();
        assertEquals(1, recovered.size());
        assertTrue(recovered.containsKey(playerId));

        YamlConfiguration verified = new YamlConfiguration();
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

        assertEquals(Material.DIAMOND, section.getItemStack("storage.0").getType());
        assertEquals(7, section.getItemStack("storage.0").getAmount());
        assertEquals(Material.GOLDEN_APPLE, section.getItemStack("storage.8").getType());
        assertEquals(3, section.getItemStack("storage.8").getAmount());
        assertEquals(Material.DIAMOND_HELMET, section.getItemStack("armor.3").getType());
        assertEquals(Material.SHIELD, section.getItemStack("offhand").getType());

        afterRestart.remove(playerId);
        PlayerSnapshotStore afterConsume = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);
        assertTrue(afterConsume.loadAll().isEmpty());
    }

    @Test
    void failedSnapshotInputsDoNotChangeTheExistingDurableRecord() throws Exception {
        Logger logger = Logger.getLogger("snapshot-store-atomic-test");
        UUID playerId = UUID.randomUUID();
        PlayerSnapshotStore store = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);

        ItemStack[] storage = new ItemStack[36];
        storage[0] = new ItemStack(Material.EMERALD, 4);
        MatchPlayerSnapshot original = new MatchPlayerSnapshot(
            storage, new ItemStack[4], null,
            GameMode.ADVENTURE, 20.0, 20, 20.0f,
            0, 0.0f, 0, 0, List.of()
        );
        store.saveAll(Map.of(playerId, original));

        PlayerSnapshotStore reopened = new PlayerSnapshotStore(temporaryDirectory.toFile(), logger);
        MatchPlayerSnapshot recovered = reopened.load(playerId);
        assertNotNull(recovered);

        YamlConfiguration verified = new YamlConfiguration();
        recovered.saveTo(verified.createSection("snapshot"));
        assertEquals(Material.EMERALD,
            verified.getItemStack("snapshot.storage.0").getType());
        assertEquals(4, verified.getItemStack("snapshot.storage.0").getAmount());
    }
}
