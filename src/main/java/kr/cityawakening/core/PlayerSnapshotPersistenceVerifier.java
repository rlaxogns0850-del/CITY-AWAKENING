package kr.cityawakening.core;

import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Executes only when the CI smoke-test JVM sets -Dcity.snapshot.selftest=true.
 * It verifies Bukkit ItemStack serialization with a real Paper server context.
 */
final class PlayerSnapshotPersistenceVerifier {
    private PlayerSnapshotPersistenceVerifier() {}

    static void verify(JavaPlugin plugin) {
        Path directory = plugin.getDataFolder().toPath().resolve("snapshot-persistence-smoke");
        UUID playerId = UUID.randomUUID();
        try {
            Files.createDirectories(directory);
            ItemStack[] storage = new ItemStack[36];
            storage[0] = new ItemStack(Material.DIAMOND, 7);
            storage[8] = new ItemStack(Material.GOLDEN_APPLE, 3);
            ItemStack[] armor = new ItemStack[4];
            armor[3] = new ItemStack(Material.DIAMOND_HELMET, 1);
            ItemStack offhand = new ItemStack(Material.SHIELD, 1);
            ItemStack cursor = new ItemStack(Material.ENDER_PEARL, 2);

            PotionEffectType speed = Registry.POTION_EFFECT_TYPE.get(NamespacedKey.minecraft("speed"));
            if (speed == null) throw new IllegalStateException("Paper registry did not provide minecraft:speed");
            PotionEffect speedEffect = new PotionEffect(speed, 160, 1, false, true, true);

            MatchPlayerSnapshot original = new MatchPlayerSnapshot(
                storage, armor, offhand, cursor,
                5, true, false,
                GameMode.SURVIVAL, 16.5, 13, 5.25f,
                9, 0.75f, 111, 40, List.of(speedEffect)
            );

            PlayerSnapshotStore store = new PlayerSnapshotStore(directory.toFile(), plugin.getLogger());
            store.saveAll(Map.of(playerId, original));

            // New store object simulates a fresh plugin process reading the persisted YAML.
            PlayerSnapshotStore reopened = new PlayerSnapshotStore(directory.toFile(), plugin.getLogger());
            MatchPlayerSnapshot recovered = reopened.load(playerId);
            if (recovered == null) throw new IllegalStateException("Snapshot was not found after store recreation");

            YamlConfiguration verification = new YamlConfiguration();
            recovered.saveTo(verification.createSection("snapshot"));
            if (verification.getItemStack("snapshot.storage.0") == null
                || verification.getItemStack("snapshot.storage.0").getType() != Material.DIAMOND
                || verification.getItemStack("snapshot.storage.0").getAmount() != 7)
                throw new IllegalStateException("Storage slot 0 did not survive snapshot serialization");
            if (verification.getItemStack("snapshot.storage.8") == null
                || verification.getItemStack("snapshot.storage.8").getType() != Material.GOLDEN_APPLE
                || verification.getItemStack("snapshot.storage.8").getAmount() != 3)
                throw new IllegalStateException("Storage slot 8 did not survive snapshot serialization");
            if (verification.getItemStack("snapshot.armor.3") == null
                || verification.getItemStack("snapshot.armor.3").getType() != Material.DIAMOND_HELMET)
                throw new IllegalStateException("Armor did not survive snapshot serialization");
            if (verification.getItemStack("snapshot.offhand") == null
                || verification.getItemStack("snapshot.offhand").getType() != Material.SHIELD)
                throw new IllegalStateException("Offhand did not survive snapshot serialization");
            if (verification.getItemStack("snapshot.cursor") == null
                || verification.getItemStack("snapshot.cursor").getType() != Material.ENDER_PEARL
                || verification.getItemStack("snapshot.cursor").getAmount() != 2)
                throw new IllegalStateException("Cursor item did not survive snapshot serialization");
            if (verification.getInt("snapshot.held-slot") != 5
                || !verification.getBoolean("snapshot.allow-flight")
                || verification.getBoolean("snapshot.flying"))
                throw new IllegalStateException("Selected slot or flight state did not survive snapshot serialization");
            if (!"minecraft:speed".equals(verification.getString("snapshot.effects.0.type")))
                throw new IllegalStateException("Potion effects did not survive snapshot serialization");
            if (verification.getInt("snapshot.effects.0.duration") != 160)
                throw new IllegalStateException("Potion effect duration did not survive snapshot serialization");

            reopened.remove(playerId);
            if (!new PlayerSnapshotStore(directory.toFile(), plugin.getLogger()).loadAll().isEmpty())
                throw new IllegalStateException("Snapshot deletion did not persist");

            plugin.getLogger().info("Player snapshot persistence self-test passed: storage, armor, offhand, stats, effects, restart reload and consume.");
        } catch (RuntimeException | IOException ex) {
            throw new IllegalStateException("Player snapshot persistence self-test failed", ex);
        } finally {
            if (Files.exists(directory)) {
                try (Stream<Path> files = Files.walk(directory)) {
                    for (Path path : files.sorted(Comparator.reverseOrder()).toList()) {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException cleanupError) {
                            plugin.getLogger().warning("Could not remove snapshot verification file " + path
                                + ": " + cleanupError.getMessage());
                        }
                    }
                } catch (IOException cleanupError) {
                    plugin.getLogger().warning("Could not clean snapshot verification directory: "
                        + cleanupError.getMessage());
                }
            }
        }
    }
}
