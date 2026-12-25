package kr.cityawakening.core;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.stream.Stream;

/** Real Paper-side restart simulation for the ability usage YAML store. */
final class AbilityUsagePersistenceVerifier {
    private AbilityUsagePersistenceVerifier() { }

    static void verify(JavaPlugin plugin) {
        Path folder = plugin.getDataFolder().toPath().resolve("ability-usage-selftest");
        try {
            Files.createDirectories(folder);
            AbilityUsageTracker first = new AbilityUsageTracker(plugin, folder.toFile());
            first.recordSelection("selftest", "능력 통계 자가진단");
            first.recordActiveUse("selftest", "능력 통계 자가진단");
            first.recordUltimateUse("selftest", "능력 통계 자가진단");
            first.flush();

            // A new tracker instance represents a fresh plugin process loading the same YAML.
            AbilityUsageTracker reopened = new AbilityUsageTracker(plugin, folder.toFile());
            AbilityUsageTracker.AbilityUsage saved = reopened.top(10).stream()
                .filter(row -> row.id().equals("selftest")).findFirst()
                .orElseThrow(() -> new IllegalStateException("Persisted ability row was not reloaded"));
            require(saved.selections() == 1, "Selection count did not survive reload");
            require(saved.activeUses() == 1, "Active-use count did not survive reload");
            require(saved.ultimateUses() == 1, "Ultimate-use count did not survive reload");

            reopened.recordActiveUse("selftest", "능력 통계 자가진단");
            reopened.flush();
            AbilityUsageTracker secondReload = new AbilityUsageTracker(plugin, folder.toFile());
            AbilityUsageTracker.AbilityUsage updated = secondReload.top(10).stream()
                .filter(row -> row.id().equals("selftest")).findFirst()
                .orElseThrow(() -> new IllegalStateException("Updated ability row was not reloaded"));
            require(updated.selections() == 1, "Selection count was overwritten during update");
            require(updated.activeUses() == 2, "Active-use count did not accumulate");
            require(updated.ultimateUses() == 1, "Ultimate-use count was overwritten during update");

            plugin.getLogger().info("Ability usage telemetry self-test passed: select/active/ultimate counters, flush, new-store reload and incremental update.");
        } catch (RuntimeException | IOException ex) {
            throw new IllegalStateException("Ability usage telemetry persistence self-test failed", ex);
        } finally {
            if (Files.exists(folder)) {
                try (Stream<Path> paths = Files.walk(folder)) {
                    for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException cleanupError) {
                            plugin.getLogger().warning("Could not clean ability usage self-test file "
                                + path + ": " + cleanupError.getMessage());
                        }
                    }
                } catch (IOException cleanupError) {
                    plugin.getLogger().warning("Could not clean ability usage self-test directory: "
                        + cleanupError.getMessage());
                }
            }
        }
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
}
